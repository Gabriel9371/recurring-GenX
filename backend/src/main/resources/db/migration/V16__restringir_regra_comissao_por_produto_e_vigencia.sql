-- =============================================================================
-- Revisao de integridade (C): restricoes de regra de comissao
-- Produto obrigatorio, vigencia valida e uma unica regra ativa por produto/data.
-- =============================================================================

ALTER TABLE regra_comissao
    ALTER COLUMN vigencia_inicio SET NOT NULL,
    ADD CONSTRAINT ck_regra_comissao_produto_obrigatorio CHECK (produto_id IS NOT NULL) NOT VALID,
    ADD CONSTRAINT fk_regra_comissao_produto FOREIGN KEY (produto_id) REFERENCES produto (id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_regra_comissao_vigencia CHECK (vigencia_fim IS NULL OR vigencia_fim >= vigencia_inicio),
    -- D2: no maximo uma regra ativa vigente por produto em cada data.
    ADD CONSTRAINT ex_regra_comissao_vigencia EXCLUDE USING gist (
        produto_id WITH =,
        daterange(vigencia_inicio, vigencia_fim, '[]') WITH &&
    ) WHERE (ativo);

-- Versoes da mesma regra repetem o nome: unicidade global removida.
DROP INDEX uk_regra_comissao_nome;
CREATE INDEX ix_regra_comissao_nome    ON regra_comissao (lower(nome));
CREATE INDEX ix_regra_comissao_produto ON regra_comissao (produto_id, vigencia_inicio);
