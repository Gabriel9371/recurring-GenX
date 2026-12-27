-- -----------------------------------------------------------------------------
-- 3 / 10. Venda: modelo x valores, transicoes, protecao e cancelamento
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_venda() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_modelo VARCHAR(20);
BEGIN
    -- 10. Compatibilidade com o modelo de cobranca (FOR SHARE: o modelo nao
    -- muda enquanto a venda e gravada).
    SELECT modelo_cobranca INTO v_modelo FROM produto WHERE id = NEW.produto_id FOR SHARE;
    IF FOUND AND NOT fn_valores_venda_compativeis(v_modelo, NEW.status,
                         NEW.valor_unico, NEW.valor_adesao, NEW.valor_mensalidade) THEN
        RAISE EXCEPTION 'Valores da venda incompativeis com o modelo % do produto % (status %)',
            v_modelo, NEW.produto_id, NEW.status
            USING ERRCODE = 'check_violation';
    END IF;

    IF TG_OP = 'INSERT' THEN
        RETURN NEW;
    END IF;

    -- D7. Transicoes de status.
    IF NEW.status IS DISTINCT FROM OLD.status AND NOT (
           (OLD.status = 'EM_NEGOCIACAO' AND NEW.status IN ('FECHADA', 'PERDIDA', 'CANCELADA'))
        OR (OLD.status = 'FECHADA'       AND NEW.status = 'CANCELADA')
    ) THEN
        RAISE EXCEPTION 'Transicao de status da venda % nao permitida: % -> %', OLD.id, OLD.status, NEW.status
            USING ERRCODE = 'check_violation';
    END IF;

    -- 3. Dados comerciais congelados fora de EM_NEGOCIACAO ou com dependentes.
    IF (OLD.status <> 'EM_NEGOCIACAO'
        OR EXISTS (SELECT 1 FROM comissao WHERE venda_id = OLD.id)
        OR EXISTS (SELECT 1 FROM contrato WHERE venda_id = OLD.id))
       AND (NEW.cliente_id, NEW.produto_id, NEW.negociacao_id,
            NEW.valor_unico, NEW.valor_adesao, NEW.valor_mensalidade,
            NEW.data_venda, NEW.data_fechamento)
           IS DISTINCT FROM
           (OLD.cliente_id, OLD.produto_id, OLD.negociacao_id,
            OLD.valor_unico, OLD.valor_adesao, OLD.valor_mensalidade,
            OLD.data_venda, OLD.data_fechamento) THEN
        RAISE EXCEPTION 'Venda % (%) nao permite alterar cliente, produto, negociacao, valores ou datas; cancele e registre nova venda',
            OLD.id, OLD.status
            USING ERRCODE = 'restrict_violation';
    END IF;

    IF OLD.status = 'CANCELADA'
       AND (NEW.data_cancelamento, NEW.motivo_cancelamento)
           IS DISTINCT FROM (OLD.data_cancelamento, OLD.motivo_cancelamento) THEN
        RAISE EXCEPTION 'Cancelamento da venda % ja registrado e nao pode ser alterado', OLD.id
            USING ERRCODE = 'restrict_violation';
    END IF;

    -- D6. Cancelar venda exige comissao e contrato cancelados antes.
    IF NEW.status = 'CANCELADA' AND OLD.status <> 'CANCELADA' THEN
        IF EXISTS (SELECT 1 FROM comissao WHERE venda_id = OLD.id AND status <> 'CANCELADA') THEN
            RAISE EXCEPTION 'Venda % tem comissao ativa: cancele a comissao antes', OLD.id
                USING ERRCODE = 'check_violation';
        END IF;
        IF EXISTS (SELECT 1 FROM contrato WHERE venda_id = OLD.id AND status <> 'CANCELADO') THEN
            RAISE EXCEPTION 'Venda % tem contrato nao cancelado: cancele o contrato antes', OLD.id
                USING ERRCODE = 'check_violation';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_venda_validar
    BEFORE INSERT OR UPDATE ON venda
    FOR EACH ROW EXECUTE FUNCTION fn_validar_venda();
