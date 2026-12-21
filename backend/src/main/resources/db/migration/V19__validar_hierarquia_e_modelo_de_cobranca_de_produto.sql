-- =============================================================================
-- Revisao de integridade (C): produto
-- Hierarquia sem ciclos e modelo de cobranca protegido.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 9. Hierarquia de produtos sem ciclos (profundidade livre)
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_hierarquia_produto() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.produto_pai_id IS NULL
       OR (TG_OP = 'UPDATE' AND NEW.produto_pai_id IS NOT DISTINCT FROM OLD.produto_pai_id) THEN
        RETURN NEW;
    END IF;

    -- Serializa mudancas de hierarquia: evita que A->B e B->A concorrentes
    -- passem cada uma pela verificacao sem enxergar a outra.
    PERFORM pg_advisory_xact_lock(hashtextextended('recurring_genx.produto_hierarquia', 0));

    IF EXISTS (
        WITH RECURSIVE ancestrais (id) AS (
            SELECT NEW.produto_pai_id
            UNION
            SELECT p.produto_pai_id
              FROM produto p JOIN ancestrais a ON p.id = a.id
             WHERE p.produto_pai_id IS NOT NULL
        )
        SELECT 1 FROM ancestrais WHERE id = NEW.id
    ) THEN
        RAISE EXCEPTION 'Produto % nao pode ter % como pai: criaria um ciclo na hierarquia',
            NEW.id, NEW.produto_pai_id
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_produto_validar_hierarquia
    BEFORE INSERT OR UPDATE OF produto_pai_id ON produto
    FOR EACH ROW EXECUTE FUNCTION fn_validar_hierarquia_produto();

-- -----------------------------------------------------------------------------
-- 10. Modelo de cobranca nao muda se ja ha vendas ou regras incompativeis
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_modelo_produto() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.modelo_cobranca IS DISTINCT FROM OLD.modelo_cobranca THEN
        IF EXISTS (SELECT 1 FROM venda WHERE produto_id = OLD.id) THEN
            RAISE EXCEPTION 'Modelo de cobranca do produto % nao pode mudar: ha vendas registradas', OLD.id
                USING ERRCODE = 'check_violation';
        END IF;
        IF EXISTS (SELECT 1 FROM regra_comissao
                    WHERE produto_id = OLD.id
                      AND NOT fn_base_calculo_compativel(NEW.modelo_cobranca, base_calculo)) THEN
            RAISE EXCEPTION 'Modelo de cobranca do produto % nao pode mudar: ha regras de comissao com base incompativel', OLD.id
                USING ERRCODE = 'check_violation';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_produto_validar_modelo
    BEFORE UPDATE OF modelo_cobranca ON produto
    FOR EACH ROW EXECUTE FUNCTION fn_validar_modelo_produto();
