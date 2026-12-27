-- =============================================================================
-- Revisao de integridade (C): recebimentos e estornos parciais
-- Permite varios estornos por recebimento (limitados ao valor recebido) e
-- bloqueia recebimentos em comissao cancelada.
-- =============================================================================

-- 7. Estornos parciais: varios estornos por recebimento.
ALTER TABLE estorno_recebimento DROP CONSTRAINT uk_estorno_recebimento_recebimento;
CREATE INDEX ix_estorno_recebimento_recebimento ON estorno_recebimento (recebimento_id);

-- -----------------------------------------------------------------------------
-- Recebimento: acrescenta bloqueio para comissao cancelada (limite mantido)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_validar_recebimento() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_valor_parcela NUMERIC(12,2);
    v_comissao_id   BIGINT;
    v_recebido      NUMERIC(12,2);
BEGIN
    SELECT valor, comissao_id INTO v_valor_parcela, v_comissao_id
      FROM parcela_comissao
     WHERE id = NEW.parcela_comissao_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RETURN NEW; -- a FK reporta o erro
    END IF;

    IF EXISTS (SELECT 1 FROM comissao WHERE id = v_comissao_id AND status = 'CANCELADA') THEN
        RAISE EXCEPTION 'Comissao % cancelada: nao aceita recebimentos', v_comissao_id
            USING ERRCODE = 'check_violation';
    END IF;

    v_recebido := fn_valor_recebido_parcela(NEW.parcela_comissao_id);

    IF v_recebido + NEW.valor > v_valor_parcela THEN
        RAISE EXCEPTION 'Recebimento de % ultrapassa o saldo da parcela % (valor %, ja recebido %)',
            NEW.valor, NEW.parcela_comissao_id, v_valor_parcela, v_recebido
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NEW;
END;
$$;

-- -----------------------------------------------------------------------------
-- 7. Estorno parcial: soma dos estornos <= valor do recebimento
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_validar_estorno() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_valor_recebimento NUMERIC(12,2);
    v_data_recebimento  DATE;
    v_estornado         NUMERIC(12,2);
BEGIN
    -- Lock no recebimento: serializa estornos concorrentes do mesmo recebimento.
    SELECT valor, data_recebimento INTO v_valor_recebimento, v_data_recebimento
      FROM recebimento
     WHERE id = NEW.recebimento_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RETURN NEW; -- a FK reporta o erro
    END IF;

    IF NEW.data_estorno < v_data_recebimento THEN
        RAISE EXCEPTION 'Data do estorno (%) anterior a data do recebimento % (%)',
            NEW.data_estorno, NEW.recebimento_id, v_data_recebimento
            USING ERRCODE = 'check_violation';
    END IF;

    SELECT COALESCE(SUM(valor), 0) INTO v_estornado
      FROM estorno_recebimento WHERE recebimento_id = NEW.recebimento_id;

    IF v_estornado + NEW.valor > v_valor_recebimento THEN
        RAISE EXCEPTION 'Estorno de % ultrapassa o saldo estornavel do recebimento % (valor %, ja estornado %)',
            NEW.valor, NEW.recebimento_id, v_valor_recebimento, v_estornado
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NEW;
END;
$$;
