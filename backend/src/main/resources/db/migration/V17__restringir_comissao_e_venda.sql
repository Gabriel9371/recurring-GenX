-- =============================================================================
-- Revisao de integridade (C): restricoes de comissao e venda
-- Status/cancelamento de comissao e data da venda.
-- =============================================================================

-- 2. Comissao
ALTER TABLE comissao
    ADD CONSTRAINT ck_comissao_status CHECK (status IN ('ATIVA', 'CANCELADA')),
    ADD CONSTRAINT ck_comissao_cancelamento CHECK (
        (status =  'CANCELADA' AND data_cancelamento IS NOT NULL
                               AND motivo_cancelamento IS NOT NULL AND btrim(motivo_cancelamento) <> '')
     OR (status <> 'CANCELADA' AND data_cancelamento IS NULL AND motivo_cancelamento IS NULL)
    ),
    DROP CONSTRAINT ck_comissao_valores,
    -- Toda parcela e > 0 e ha ao menos uma, logo o total e > 0.
    ADD CONSTRAINT ck_comissao_valores CHECK (valor_base >= 0 AND valor_total > 0);

CREATE INDEX ix_comissao_status ON comissao (status);

-- 4. Venda
ALTER TABLE venda
    ADD CONSTRAINT ck_venda_fechada_com_data_venda CHECK (status <> 'FECHADA' OR data_venda IS NOT NULL),
    ADD CONSTRAINT ck_venda_data_venda_fechamento CHECK (
        data_venda IS NULL OR data_fechamento IS NULL OR data_venda <= data_fechamento);

CREATE INDEX ix_venda_data_venda ON venda (data_venda);
