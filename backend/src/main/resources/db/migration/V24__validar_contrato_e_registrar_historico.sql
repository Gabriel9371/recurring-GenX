-- -----------------------------------------------------------------------------
-- D8 / D15. Contrato: venda FECHADA, produto recorrente, venda fixa
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_contrato() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_venda_status VARCHAR(20);
    v_modelo       VARCHAR(20);
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.venda_id <> OLD.venda_id THEN
        RAISE EXCEPTION 'Contrato % nao pode mudar de venda de origem', OLD.id
            USING ERRCODE = 'restrict_violation';
    END IF;

    SELECT v.status, p.modelo_cobranca INTO v_venda_status, v_modelo
      FROM venda v JOIN produto p ON p.id = v.produto_id
     WHERE v.id = NEW.venda_id
       FOR SHARE OF v;

    IF NOT FOUND THEN
        RETURN NEW; -- a FK reporta o erro
    END IF;

    IF TG_OP = 'INSERT' AND v_modelo = 'UNICA' THEN
        RAISE EXCEPTION 'Contrato exige produto recorrente (venda % e de produto com cobranca UNICA)', NEW.venda_id
            USING ERRCODE = 'check_violation';
    END IF;

    -- Contrato so existe (ou volta a ficar nao cancelado) com venda FECHADA.
    IF NEW.status <> 'CANCELADO' AND v_venda_status <> 'FECHADA' THEN
        RAISE EXCEPTION 'Contrato exige venda FECHADA (venda % esta %)', NEW.venda_id, v_venda_status
            USING ERRCODE = 'check_violation';
    END IF;
    IF TG_OP = 'INSERT' AND v_venda_status <> 'FECHADA' THEN
        RAISE EXCEPTION 'Contrato exige venda FECHADA (venda % esta %)', NEW.venda_id, v_venda_status
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_contrato_validar
    BEFORE INSERT OR UPDATE ON contrato
    FOR EACH ROW EXECUTE FUNCTION fn_validar_contrato();

-- -----------------------------------------------------------------------------
-- 6. Historico automatico do contrato (D11)
-- Contexto opcional, definido pela aplicacao dentro da transacao:
--   SELECT set_config('app.motivo', '<texto>', true);
--   SELECT set_config('app.renovacao_id', '<id>', true);
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_registrar_historico_contrato() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_motivo       TEXT   := NULLIF(current_setting('app.motivo', true), '');
    v_renovacao_id BIGINT := NULLIF(current_setting('app.renovacao_id', true), '')::BIGINT;
    v_campos       TEXT[] := '{}';
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO historico_contrato (
            contrato_id, renovacao_id, descricao, motivo,
            status_anterior, status_novo,
            valor_mensalidade_anterior, valor_mensalidade_novo,
            dia_vencimento_anterior, dia_vencimento_novo,
            data_inicio_anterior, data_inicio_novo,
            data_fim_anterior, data_fim_novo)
        VALUES (
            NEW.id, v_renovacao_id, 'Contrato criado', v_motivo,
            NULL, NEW.status,
            NULL, NEW.valor_mensalidade,
            NULL, NEW.dia_vencimento,
            NULL, NEW.data_inicio,
            NULL, NEW.data_fim);
        RETURN NULL;
    END IF;

    IF NEW.status            IS DISTINCT FROM OLD.status            THEN v_campos := v_campos || 'status'::TEXT;            END IF;
    IF NEW.valor_mensalidade IS DISTINCT FROM OLD.valor_mensalidade THEN v_campos := v_campos || 'valor_mensalidade'::TEXT; END IF;
    IF NEW.dia_vencimento    IS DISTINCT FROM OLD.dia_vencimento    THEN v_campos := v_campos || 'dia_vencimento'::TEXT;    END IF;
    IF NEW.data_inicio       IS DISTINCT FROM OLD.data_inicio       THEN v_campos := v_campos || 'data_inicio'::TEXT;       END IF;
    IF NEW.data_fim          IS DISTINCT FROM OLD.data_fim          THEN v_campos := v_campos || 'data_fim'::TEXT;          END IF;

    IF cardinality(v_campos) = 0 THEN
        RETURN NULL; -- nenhum campo rastreado mudou
    END IF;

    -- Estado completo antes/depois: campos inalterados tem anterior = novo.
    INSERT INTO historico_contrato (
        contrato_id, renovacao_id, descricao, motivo,
        status_anterior, status_novo,
        valor_mensalidade_anterior, valor_mensalidade_novo,
        dia_vencimento_anterior, dia_vencimento_novo,
        data_inicio_anterior, data_inicio_novo,
        data_fim_anterior, data_fim_novo)
    VALUES (
        NEW.id, v_renovacao_id, 'Alterado: ' || array_to_string(v_campos, ', '), v_motivo,
        OLD.status, NEW.status,
        OLD.valor_mensalidade, NEW.valor_mensalidade,
        OLD.dia_vencimento, NEW.dia_vencimento,
        OLD.data_inicio, NEW.data_inicio,
        OLD.data_fim, NEW.data_fim);

    RETURN NULL;
END;
$$;

CREATE TRIGGER tg_contrato_historico
    AFTER INSERT OR UPDATE ON contrato
    FOR EACH ROW EXECUTE FUNCTION fn_registrar_historico_contrato();
