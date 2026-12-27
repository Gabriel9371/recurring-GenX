-- =============================================================================
-- Comissao mensal recorrente
-- Alem da comissao do fechamento (uma por venda), a venda com contrato ativo pode
-- render uma comissao por mes sobre a mensalidade. Cada mes e uma comissao propria,
-- de uma parcela, identificada pela competencia (primeiro dia do mes de recebimento).
-- =============================================================================

ALTER TABLE regra_comissao
    ADD COLUMN recorrente BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT ck_regra_comissao_recorrente CHECK (
        NOT recorrente OR (base_calculo = 'MENSALIDADE' AND quantidade_parcelas = 1)),
    -- Um produto pode ter, na mesma data, uma regra do fechamento e uma mensal.
    DROP CONSTRAINT ex_regra_comissao_vigencia,
    ADD CONSTRAINT ex_regra_comissao_vigencia EXCLUDE USING gist (
        produto_id WITH =,
        (recorrente::int) WITH =,
        daterange(vigencia_inicio, vigencia_fim, '[]') WITH &&
    ) WHERE (ativo);

ALTER TABLE comissao
    -- NULL: comissao do fechamento da venda.
    ADD COLUMN competencia DATE,
    ADD CONSTRAINT ck_comissao_competencia CHECK (competencia IS NULL OR extract(day FROM competencia) = 1),
    DROP CONSTRAINT uk_comissao_venda;

CREATE UNIQUE INDEX uk_comissao_venda ON comissao (venda_id) WHERE competencia IS NULL;
CREATE UNIQUE INDEX uk_comissao_venda_competencia ON comissao (venda_id, competencia);

-- V20, mais: a recorrencia tambem fica congelada depois do uso.
CREATE OR REPLACE FUNCTION fn_validar_regra_comissao() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_modelo      VARCHAR(20);
    v_ultima_data DATE;
BEGIN
    SELECT modelo_cobranca INTO v_modelo FROM produto WHERE id = NEW.produto_id FOR SHARE;
    IF FOUND AND NOT fn_base_calculo_compativel(v_modelo, NEW.base_calculo) THEN
        RAISE EXCEPTION 'Base de calculo % incompativel com o modelo % do produto %',
            NEW.base_calculo, v_modelo, NEW.produto_id
            USING ERRCODE = 'check_violation';
    END IF;

    IF TG_OP = 'UPDATE' AND EXISTS (SELECT 1 FROM comissao WHERE regra_comissao_id = OLD.id) THEN
        -- Regra usada: parametros congelados. Mudanca = encerrar vigencia e criar nova versao.
        IF (NEW.produto_id, NEW.base_calculo, NEW.tipo_calculo, NEW.percentual, NEW.valor_fixo,
            NEW.quantidade_parcelas, NEW.vigencia_inicio, NEW.recorrente)
           IS DISTINCT FROM
           (OLD.produto_id, OLD.base_calculo, OLD.tipo_calculo, OLD.percentual, OLD.valor_fixo,
            OLD.quantidade_parcelas, OLD.vigencia_inicio, OLD.recorrente) THEN
            RAISE EXCEPTION 'Regra de comissao % ja aplicada: parametros imutaveis (encerre a vigencia e crie nova versao)', OLD.id
                USING ERRCODE = 'restrict_violation';
        END IF;

        IF NEW.vigencia_fim IS DISTINCT FROM OLD.vigencia_fim AND NEW.vigencia_fim IS NOT NULL THEN
            SELECT max(v.data_venda) INTO v_ultima_data
              FROM comissao c JOIN venda v ON v.id = c.venda_id
             WHERE c.regra_comissao_id = OLD.id;
            IF NEW.vigencia_fim < v_ultima_data THEN
                RAISE EXCEPTION 'Vigencia da regra % nao pode terminar em %: ha comissao de venda em %',
                    OLD.id, NEW.vigencia_fim, v_ultima_data
                    USING ERRCODE = 'check_violation';
            END IF;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

-- V22, mais: competencia so com regra recorrente; valores da comissao mensal
-- acompanham o contrato enquanto nada foi recebido.
CREATE OR REPLACE FUNCTION fn_validar_comissao() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_venda_status  VARCHAR(20);
    v_venda_produto BIGINT;
    v_data_venda    DATE;
    v_regra         regra_comissao%ROWTYPE;
    v_recebido      NUMERIC(12,2);
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.status <> 'ATIVA' THEN
            RAISE EXCEPTION 'Comissao deve ser criada com status ATIVA'
                USING ERRCODE = 'check_violation';
        END IF;

        -- FOR SHARE: a venda nao e cancelada/alterada enquanto a comissao e criada.
        SELECT status, produto_id, data_venda INTO v_venda_status, v_venda_produto, v_data_venda
          FROM venda WHERE id = NEW.venda_id FOR SHARE;
        IF NOT FOUND THEN
            RETURN NEW; -- a FK reporta o erro
        END IF;
        IF v_venda_status <> 'FECHADA' THEN
            RAISE EXCEPTION 'Comissao exige venda FECHADA (venda % esta %)', NEW.venda_id, v_venda_status
                USING ERRCODE = 'check_violation';
        END IF;

        SELECT * INTO v_regra FROM regra_comissao WHERE id = NEW.regra_comissao_id FOR SHARE;
        IF NOT FOUND THEN
            RETURN NEW;
        END IF;
        IF v_regra.produto_id IS DISTINCT FROM v_venda_produto THEN
            RAISE EXCEPTION 'Regra % e do produto %, mas a venda % e do produto %',
                v_regra.id, v_regra.produto_id, NEW.venda_id, v_venda_produto
                USING ERRCODE = 'check_violation';
        END IF;
        IF v_regra.recorrente <> (NEW.competencia IS NOT NULL) THEN
            RAISE EXCEPTION 'Regra % recorrente exige competencia, e regra nao recorrente nao a aceita', v_regra.id
                USING ERRCODE = 'check_violation';
        END IF;
        IF NOT v_regra.ativo THEN
            RAISE EXCEPTION 'Regra % esta inativa', v_regra.id USING ERRCODE = 'check_violation';
        END IF;
        IF v_data_venda < v_regra.vigencia_inicio
           OR (v_regra.vigencia_fim IS NOT NULL AND v_data_venda > v_regra.vigencia_fim) THEN
            RAISE EXCEPTION 'Regra % nao estava vigente na data da venda (%)', v_regra.id, v_data_venda
                USING ERRCODE = 'check_violation';
        END IF;
        IF (NEW.regra_base_calculo, NEW.regra_tipo_calculo, NEW.regra_percentual,
            NEW.regra_valor_fixo, NEW.regra_quantidade_parcelas)
           IS DISTINCT FROM
           (v_regra.base_calculo, v_regra.tipo_calculo, v_regra.percentual,
            v_regra.valor_fixo, v_regra.quantidade_parcelas) THEN
            RAISE EXCEPTION 'Snapshot da comissao difere dos parametros da regra %', v_regra.id
                USING ERRCODE = 'check_violation';
        END IF;
        RETURN NEW;
    END IF;

    -- UPDATE
    IF OLD.status = 'CANCELADA' THEN
        RAISE EXCEPTION 'Comissao % cancelada: registro definitivo', OLD.id
            USING ERRCODE = 'restrict_violation';
    END IF;

    IF (NEW.venda_id, NEW.regra_comissao_id, NEW.regra_nome, NEW.regra_base_calculo,
        NEW.regra_tipo_calculo, NEW.regra_percentual, NEW.regra_valor_fixo,
        NEW.regra_quantidade_parcelas, NEW.competencia, NEW.criado_em)
       IS DISTINCT FROM
       (OLD.venda_id, OLD.regra_comissao_id, OLD.regra_nome, OLD.regra_base_calculo,
        OLD.regra_tipo_calculo, OLD.regra_percentual, OLD.regra_valor_fixo,
        OLD.regra_quantidade_parcelas, OLD.competencia, OLD.criado_em) THEN
        RAISE EXCEPTION 'Comissao %: venda, regra, snapshot e competencia sao imutaveis', OLD.id
            USING ERRCODE = 'restrict_violation';
    END IF;

    -- Os valores so mudam na comissao mensal, para acompanhar a mensalidade do contrato,
    -- e enquanto nada foi recebido. O lock nas parcelas serializa com recebimentos.
    IF (NEW.valor_base, NEW.valor_total) IS DISTINCT FROM (OLD.valor_base, OLD.valor_total) THEN
        IF OLD.competencia IS NULL THEN
            RAISE EXCEPTION 'Comissao %: valores sao imutaveis', OLD.id
                USING ERRCODE = 'restrict_violation';
        END IF;
        PERFORM 1 FROM parcela_comissao WHERE comissao_id = OLD.id FOR UPDATE;
        SELECT COALESCE(SUM(fn_valor_recebido_parcela(id)), 0) INTO v_recebido
          FROM parcela_comissao WHERE comissao_id = OLD.id;
        IF v_recebido <> 0 THEN
            RAISE EXCEPTION 'Comissao % ja tem valor recebido: valores sao imutaveis', OLD.id
                USING ERRCODE = 'restrict_violation';
        END IF;
    END IF;

    -- D5. Cancelamento so com recebido liquido zero. O lock nas parcelas
    -- serializa com recebimentos concorrentes (que travam a parcela).
    IF NEW.status = 'CANCELADA' THEN
        PERFORM 1 FROM parcela_comissao WHERE comissao_id = OLD.id FOR UPDATE;
        SELECT COALESCE(SUM(fn_valor_recebido_parcela(id)), 0) INTO v_recebido
          FROM parcela_comissao WHERE comissao_id = OLD.id;
        IF v_recebido <> 0 THEN
            RAISE EXCEPTION 'Comissao % tem % recebido (liquido): estorne os recebimentos antes de cancelar',
                OLD.id, v_recebido
                USING ERRCODE = 'check_violation';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;
