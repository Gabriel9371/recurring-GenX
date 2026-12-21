-- -----------------------------------------------------------------------------
-- 1 / 2 / 3. Comissao: origem valida, snapshot congelado, cancelamento
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_comissao() RETURNS trigger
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
        NEW.regra_quantidade_parcelas, NEW.valor_base, NEW.valor_total, NEW.criado_em)
       IS DISTINCT FROM
       (OLD.venda_id, OLD.regra_comissao_id, OLD.regra_nome, OLD.regra_base_calculo,
        OLD.regra_tipo_calculo, OLD.regra_percentual, OLD.regra_valor_fixo,
        OLD.regra_quantidade_parcelas, OLD.valor_base, OLD.valor_total, OLD.criado_em) THEN
        RAISE EXCEPTION 'Comissao %: venda, regra, snapshot e valores sao imutaveis', OLD.id
            USING ERRCODE = 'restrict_violation';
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

CREATE TRIGGER tg_comissao_validar
    BEFORE INSERT OR UPDATE ON comissao
    FOR EACH ROW EXECUTE FUNCTION fn_validar_comissao();

-- -----------------------------------------------------------------------------
-- Parcelas: comissao fixa e nao cancelada
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_parcela_comissao() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.comissao_id <> OLD.comissao_id THEN
        RAISE EXCEPTION 'Parcela % nao pode mudar de comissao', OLD.id
            USING ERRCODE = 'restrict_violation';
    END IF;
    IF EXISTS (SELECT 1 FROM comissao WHERE id = NEW.comissao_id AND status = 'CANCELADA') THEN
        RAISE EXCEPTION 'Comissao % cancelada: parcelas nao podem ser criadas ou alteradas', NEW.comissao_id
            USING ERRCODE = 'restrict_violation';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_parcela_comissao_validar
    BEFORE INSERT OR UPDATE ON parcela_comissao
    FOR EACH ROW EXECUTE FUNCTION fn_validar_parcela_comissao();

-- -----------------------------------------------------------------------------
-- 8. Parcelas x comissao, verificado no COMMIT (DEFERRABLE INITIALLY DEFERRED):
-- a aplicacao cria comissao e parcelas na mesma transacao.
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_verificar_parcelas_comissao() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_comissao_id BIGINT;
    v_total       NUMERIC(12,2);
    v_qtd         INTEGER;
    v_soma        NUMERIC(12,2);
    v_n           INTEGER;
    v_min         INTEGER;
    v_max         INTEGER;
BEGIN
    IF TG_TABLE_NAME = 'comissao' THEN
        v_comissao_id := NEW.id;
    ELSE
        v_comissao_id := NEW.comissao_id;
    END IF;

    SELECT valor_total, regra_quantidade_parcelas INTO v_total, v_qtd
      FROM comissao WHERE id = v_comissao_id;

    SELECT COALESCE(SUM(valor), 0), count(*), min(numero), max(numero)
      INTO v_soma, v_n, v_min, v_max
      FROM parcela_comissao WHERE comissao_id = v_comissao_id;

    -- numero e unico por comissao: n = qtd, min = 1, max = qtd => 1..qtd sem lacunas.
    IF v_n <> v_qtd OR v_min IS DISTINCT FROM 1 OR v_max IS DISTINCT FROM v_qtd THEN
        RAISE EXCEPTION 'Comissao % deve ter parcelas numeradas de 1 a % (tem %)', v_comissao_id, v_qtd, v_n
            USING ERRCODE = 'check_violation';
    END IF;
    IF v_soma <> v_total THEN
        RAISE EXCEPTION 'Soma das parcelas da comissao % (%) difere do valor total (%)', v_comissao_id, v_soma, v_total
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER tg_comissao_verificar_parcelas
    AFTER INSERT ON comissao
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION fn_verificar_parcelas_comissao();

CREATE CONSTRAINT TRIGGER tg_parcela_comissao_verificar_parcelas
    AFTER INSERT OR UPDATE ON parcela_comissao
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION fn_verificar_parcelas_comissao();
