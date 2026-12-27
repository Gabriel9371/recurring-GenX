-- =============================================================================
-- Data prevista das parcelas ja existentes: a primeira no proximo dia 20 a partir do
-- fechamento da venda (o proprio dia 20 conta) e as outras nos meses seguintes.
-- Comissao cancelada e definitiva e fica como esta.
-- =============================================================================
UPDATE parcela_comissao p
   SET data_prevista_pagamento = (date_trunc('month', v.data_fechamento)::date + 19
           + make_interval(months => p.numero - 1
               + CASE WHEN extract(day FROM v.data_fechamento) > 20 THEN 1 ELSE 0 END))::date
  FROM comissao c JOIN venda v ON v.id = c.venda_id
 WHERE c.id = p.comissao_id
   AND c.status = 'ATIVA'
   AND v.data_fechamento IS NOT NULL
   AND p.data_prevista_pagamento IS NULL;
