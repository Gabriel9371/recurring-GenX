-- =============================================================================
-- Revisao de integridade: funcoes auxiliares
-- Usadas na validacao dos dados existentes e nos triggers.
-- =============================================================================

-- Base de calculo que faz sentido para cada modelo de cobranca.
CREATE FUNCTION fn_base_calculo_compativel(p_modelo VARCHAR, p_base VARCHAR) RETURNS BOOLEAN
LANGUAGE sql IMMUTABLE AS $$
    SELECT CASE p_modelo
             WHEN 'UNICA'              THEN p_base = 'VALOR_UNICO'
             WHEN 'RECORRENTE'         THEN p_base = 'MENSALIDADE'
             WHEN 'INICIAL_RECORRENTE' THEN p_base IN ('ADESAO', 'MENSALIDADE')
             ELSE FALSE
           END;
$$;

-- Venda compativel com o modelo: valores fora do modelo sao NULL; venda
-- FECHADA tem os valores do modelo preenchidos (zero e permitido: isencao).
CREATE FUNCTION fn_valores_venda_compativeis(
    p_modelo VARCHAR, p_status VARCHAR,
    p_unico NUMERIC, p_adesao NUMERIC, p_mensalidade NUMERIC) RETURNS BOOLEAN
LANGUAGE sql IMMUTABLE AS $$
    SELECT CASE p_modelo
             WHEN 'UNICA' THEN
                 p_adesao IS NULL AND p_mensalidade IS NULL
                 AND (p_status <> 'FECHADA' OR p_unico IS NOT NULL)
             WHEN 'RECORRENTE' THEN
                 p_unico IS NULL AND p_adesao IS NULL
                 AND (p_status <> 'FECHADA' OR p_mensalidade IS NOT NULL)
             WHEN 'INICIAL_RECORRENTE' THEN
                 p_unico IS NULL
                 AND (p_status <> 'FECHADA' OR (p_adesao IS NOT NULL AND p_mensalidade IS NOT NULL))
             ELSE FALSE
           END;
$$;

-- 7. Valor recebido liquido da parcela. Reescrita: com estornos parciais um
-- recebimento pode ter varios estornos, e o LEFT JOIN da versao original duplicaria valores.
CREATE OR REPLACE FUNCTION fn_valor_recebido_parcela(p_parcela_id BIGINT) RETURNS NUMERIC(12,2)
LANGUAGE sql STABLE AS $$
    SELECT (COALESCE((SELECT SUM(r.valor)
                        FROM recebimento r
                       WHERE r.parcela_comissao_id = p_parcela_id), 0)
          - COALESCE((SELECT SUM(e.valor)
                        FROM estorno_recebimento e
                        JOIN recebimento r ON r.id = e.recebimento_id
                       WHERE r.parcela_comissao_id = p_parcela_id), 0))::NUMERIC(12,2);
$$;
