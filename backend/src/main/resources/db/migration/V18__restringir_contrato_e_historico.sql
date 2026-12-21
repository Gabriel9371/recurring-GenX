-- =============================================================================
-- Revisao de integridade (C): restricoes de contrato e historico
-- Dia de vencimento e historico ligado a renovacao do mesmo contrato.
-- =============================================================================

-- 5. Contrato
ALTER TABLE contrato
    ADD CONSTRAINT ck_contrato_dia_vencimento CHECK (dia_vencimento BETWEEN 1 AND 31),
    ADD CONSTRAINT ck_contrato_dia_vencimento_obrigatorio CHECK (
        status NOT IN ('ATIVO', 'SUSPENSO') OR dia_vencimento IS NOT NULL) NOT VALID;

-- 6. Historico: renovacao referenciada deve ser do mesmo contrato.
ALTER TABLE renovacao
    ADD CONSTRAINT uk_renovacao_id_contrato UNIQUE (id, contrato_id);

ALTER TABLE historico_contrato
    DROP CONSTRAINT fk_historico_contrato_renovacao,
    ADD CONSTRAINT fk_historico_contrato_renovacao FOREIGN KEY (renovacao_id, contrato_id)
        REFERENCES renovacao (id, contrato_id) ON DELETE RESTRICT NOT VALID,
    ADD CONSTRAINT ck_historico_contrato_dia_vencimento CHECK (
        (dia_vencimento_anterior IS NULL OR dia_vencimento_anterior BETWEEN 1 AND 31) AND
        (dia_vencimento_novo     IS NULL OR dia_vencimento_novo     BETWEEN 1 AND 31));

DROP INDEX ix_historico_contrato_renovacao;
CREATE INDEX ix_historico_contrato_renovacao ON historico_contrato (renovacao_id, contrato_id);
