-- =============================================================================
-- Revisao de integridade (A): data da venda e vigencia da regra de comissao
-- Adiciona venda.data_venda e regra_comissao.produto_id/vigencia, preenchendo
-- a partir dos dados atuais quando ha fonte confiavel. Nenhuma linha e apagada.
-- =============================================================================

-- Necessaria para a exclusion constraint (BIGINT "=" em indice GiST).
CREATE EXTENSION IF NOT EXISTS btree_gist;


-- 4. data_venda: dia do aceite do cliente. Para vendas existentes, a unica
-- fonte confiavel e data_fechamento; as demais ficam NULL (sem aceite conhecido).
ALTER TABLE venda ADD COLUMN data_venda DATE;

ALTER TABLE venda DISABLE TRIGGER tg_venda_atualizado_em;   -- preserva atualizado_em
UPDATE venda SET data_venda = data_fechamento WHERE data_fechamento IS NOT NULL;
ALTER TABLE venda ENABLE TRIGGER tg_venda_atualizado_em;

-- 1. Regra x produto, com vigencia.
ALTER TABLE regra_comissao
    ADD COLUMN produto_id      BIGINT,
    ADD COLUMN vigencia_inicio DATE,
    ADD COLUMN vigencia_fim    DATE;

-- Backfill: produto inferido das comissoes que usaram a regra (somente quando
-- e um unico produto); vigencia a partir da primeira venda ou da criacao.
ALTER TABLE regra_comissao DISABLE TRIGGER tg_regra_comissao_atualizado_em;
UPDATE regra_comissao r
   SET produto_id = u.produto_id
  FROM (SELECT c.regra_comissao_id, min(v.produto_id) AS produto_id
          FROM comissao c JOIN venda v ON v.id = c.venda_id
         GROUP BY c.regra_comissao_id
        HAVING count(DISTINCT v.produto_id) = 1) u
 WHERE u.regra_comissao_id = r.id;

UPDATE regra_comissao r
   SET vigencia_inicio = LEAST(r.criado_em::date,
                               COALESCE((SELECT min(v.data_venda)
                                           FROM comissao c JOIN venda v ON v.id = c.venda_id
                                          WHERE c.regra_comissao_id = r.id),
                                        r.criado_em::date));
ALTER TABLE regra_comissao ENABLE TRIGGER tg_regra_comissao_atualizado_em;
