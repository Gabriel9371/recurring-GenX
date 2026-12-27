-- =============================================================================
-- Regras financeiras (triggers)
-- =============================================================================

-- Valor ja recebido (liquido de estornos) de uma parcela.
CREATE FUNCTION fn_valor_recebido_parcela(p_parcela_id BIGINT) RETURNS NUMERIC(12,2)
LANGUAGE sql STABLE AS $$
    SELECT COALESCE(SUM(r.valor - COALESCE(e.valor, 0)), 0)::NUMERIC(12,2)
      FROM recebimento r
      LEFT JOIN estorno_recebimento e ON e.recebimento_id = r.id
     WHERE r.parcela_comissao_id = p_parcela_id;
$$;

-- Recebimentos nao podem ultrapassar o valor da parcela.
-- O lock na parcela serializa recebimentos concorrentes da mesma parcela.
CREATE FUNCTION fn_validar_recebimento() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_valor_parcela NUMERIC(12,2);
    v_recebido      NUMERIC(12,2);
BEGIN
    SELECT valor INTO v_valor_parcela
      FROM parcela_comissao
     WHERE id = NEW.parcela_comissao_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RETURN NEW; -- a FK reporta o erro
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

CREATE TRIGGER tg_recebimento_validar
    BEFORE INSERT ON recebimento
    FOR EACH ROW EXECUTE FUNCTION fn_validar_recebimento();

-- O valor da parcela nao pode ficar abaixo do que ja foi recebido.
CREATE FUNCTION fn_validar_valor_parcela() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_recebido NUMERIC(12,2);
BEGIN
    IF NEW.valor IS DISTINCT FROM OLD.valor THEN
        v_recebido := fn_valor_recebido_parcela(NEW.id);
        IF NEW.valor < v_recebido THEN
            RAISE EXCEPTION 'Valor % da parcela % e menor que o ja recebido (%)',
                NEW.valor, NEW.id, v_recebido
                USING ERRCODE = 'check_violation';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_parcela_comissao_validar_valor
    BEFORE UPDATE OF valor ON parcela_comissao
    FOR EACH ROW EXECUTE FUNCTION fn_validar_valor_parcela();

-- Estorno integral: reproduz exatamente o valor do recebimento original.
CREATE FUNCTION fn_validar_estorno() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_valor_recebimento NUMERIC(12,2);
    v_data_recebimento  DATE;
BEGIN
    SELECT valor, data_recebimento INTO v_valor_recebimento, v_data_recebimento
      FROM recebimento
     WHERE id = NEW.recebimento_id;

    IF NOT FOUND THEN
        RETURN NEW; -- a FK reporta o erro
    END IF;

    IF NEW.valor <> v_valor_recebimento THEN
        RAISE EXCEPTION 'Estorno (%) deve ter o mesmo valor do recebimento % (%)',
            NEW.valor, NEW.recebimento_id, v_valor_recebimento
            USING ERRCODE = 'check_violation';
    END IF;

    IF NEW.data_estorno < v_data_recebimento THEN
        RAISE EXCEPTION 'Data do estorno (%) anterior a data do recebimento % (%)',
            NEW.data_estorno, NEW.recebimento_id, v_data_recebimento
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_estorno_recebimento_validar
    BEFORE INSERT ON estorno_recebimento
    FOR EACH ROW EXECUTE FUNCTION fn_validar_estorno();

