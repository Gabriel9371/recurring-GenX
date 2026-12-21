-- =============================================================================
-- Restricoes NOT VALID: validadas agora quando nao ha pendencias nos dados
-- existentes (caso normal). Com pendencias, continuam valendo para linhas
-- novas/alteradas e podem ser validadas por migration futura.
-- =============================================================================
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM regra_comissao WHERE produto_id IS NULL) THEN
        ALTER TABLE regra_comissao VALIDATE CONSTRAINT ck_regra_comissao_produto_obrigatorio;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM contrato WHERE status IN ('ATIVO', 'SUSPENSO') AND dia_vencimento IS NULL) THEN
        ALTER TABLE contrato VALIDATE CONSTRAINT ck_contrato_dia_vencimento_obrigatorio;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM historico_contrato h JOIN renovacao r ON r.id = h.renovacao_id
                    WHERE r.contrato_id <> h.contrato_id) THEN
        ALTER TABLE historico_contrato VALIDATE CONSTRAINT fk_historico_contrato_renovacao;
    END IF;
END;
$$;
