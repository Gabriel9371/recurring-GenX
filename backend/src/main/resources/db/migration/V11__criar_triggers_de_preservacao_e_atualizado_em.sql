-- =============================================================================
-- Preservacao de registros
-- =============================================================================

-- Imutaveis (nem UPDATE nem DELETE).
CREATE TRIGGER tg_recebimento_imutavel
    BEFORE UPDATE OR DELETE ON recebimento
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_alteracao();

CREATE TRIGGER tg_estorno_recebimento_imutavel
    BEFORE UPDATE OR DELETE ON estorno_recebimento
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_alteracao();

CREATE TRIGGER tg_renovacao_imutavel
    BEFORE UPDATE OR DELETE ON renovacao
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_alteracao();

CREATE TRIGGER tg_historico_contrato_imutavel
    BEFORE UPDATE OR DELETE ON historico_contrato
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_alteracao();

-- Sem exclusao fisica (alteracao permitida; cancelamento via status).
CREATE TRIGGER tg_venda_sem_exclusao
    BEFORE DELETE ON venda
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_exclusao();

CREATE TRIGGER tg_comissao_sem_exclusao
    BEFORE DELETE ON comissao
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_exclusao();

CREATE TRIGGER tg_parcela_comissao_sem_exclusao
    BEFORE DELETE ON parcela_comissao
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_exclusao();

CREATE TRIGGER tg_contrato_sem_exclusao
    BEFORE DELETE ON contrato
    FOR EACH ROW EXECUTE FUNCTION fn_impedir_exclusao();

-- TRUNCATE ignora triggers de linha: bloqueado nas tabelas comerciais.
CREATE TRIGGER tg_venda_sem_truncate               BEFORE TRUNCATE ON venda               FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_comissao_sem_truncate            BEFORE TRUNCATE ON comissao            FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_parcela_comissao_sem_truncate    BEFORE TRUNCATE ON parcela_comissao    FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_recebimento_sem_truncate         BEFORE TRUNCATE ON recebimento         FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_estorno_recebimento_sem_truncate BEFORE TRUNCATE ON estorno_recebimento FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_contrato_sem_truncate            BEFORE TRUNCATE ON contrato            FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_renovacao_sem_truncate           BEFORE TRUNCATE ON renovacao           FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();
CREATE TRIGGER tg_historico_contrato_sem_truncate  BEFORE TRUNCATE ON historico_contrato  FOR EACH STATEMENT EXECUTE FUNCTION fn_impedir_exclusao();


-- =============================================================================
-- atualizado_em automatico
-- =============================================================================
CREATE TRIGGER tg_cliente_atualizado_em          BEFORE UPDATE ON cliente          FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_categoria_atualizado_em        BEFORE UPDATE ON categoria        FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_produto_atualizado_em          BEFORE UPDATE ON produto          FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_regra_comissao_atualizado_em   BEFORE UPDATE ON regra_comissao   FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_negociacao_atualizado_em       BEFORE UPDATE ON negociacao       FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_venda_atualizado_em            BEFORE UPDATE ON venda            FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_comissao_atualizado_em         BEFORE UPDATE ON comissao         FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_parcela_comissao_atualizado_em BEFORE UPDATE ON parcela_comissao FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_contrato_atualizado_em         BEFORE UPDATE ON contrato         FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
CREATE TRIGGER tg_modelo_relatorio_atualizado_em BEFORE UPDATE ON modelo_relatorio FOR EACH ROW EXECUTE FUNCTION fn_definir_atualizado_em();
