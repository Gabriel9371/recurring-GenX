-- =============================================================================
-- Revisao de integridade (A): cancelamento de comissao, vencimento e historico de contrato
-- Novas colunas em comissao, contrato e historico_contrato.
-- =============================================================================

-- 2. Status da comissao (existentes passam a ATIVA).
ALTER TABLE comissao
    ADD COLUMN status              VARCHAR(20) NOT NULL DEFAULT 'ATIVA',
    ADD COLUMN data_cancelamento   DATE,
    ADD COLUMN motivo_cancelamento TEXT;

-- 5. Dia de vencimento.
ALTER TABLE contrato ADD COLUMN dia_vencimento SMALLINT;

-- 6. Historico estruturado: estado anterior/novo completo dos campos
-- rastreados (status ja existia) e motivo.
ALTER TABLE historico_contrato
    ADD COLUMN motivo                      TEXT,
    ADD COLUMN valor_mensalidade_anterior  NUMERIC(12,2),
    ADD COLUMN valor_mensalidade_novo      NUMERIC(12,2),
    ADD COLUMN dia_vencimento_anterior     SMALLINT,
    ADD COLUMN dia_vencimento_novo         SMALLINT,
    ADD COLUMN data_inicio_anterior        DATE,
    ADD COLUMN data_inicio_novo            DATE,
    ADD COLUMN data_fim_anterior           DATE,
    ADD COLUMN data_fim_novo               DATE;
