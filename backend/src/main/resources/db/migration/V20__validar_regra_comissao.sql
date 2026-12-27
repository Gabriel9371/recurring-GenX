-- -----------------------------------------------------------------------------
-- 1. Regra de comissao: compatibilidade e imutabilidade apos uso
-- -----------------------------------------------------------------------------
CREATE FUNCTION fn_validar_regra_comissao() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_modelo      VARCHAR(20);
    v_ultima_data DATE;
BEGIN
    SELECT modelo_cobranca INTO v_modelo FROM produto WHERE id = NEW.produto_id FOR SHARE;
    IF FOUND AND NOT fn_base_calculo_compativel(v_modelo, NEW.base_calculo) THEN
        RAISE EXCEPTION 'Base de calculo % incompativel com o modelo % do produto %',
            NEW.base_calculo, v_modelo, NEW.produto_id
            USING ERRCODE = 'check_violation';
    END IF;

    IF TG_OP = 'UPDATE' AND EXISTS (SELECT 1 FROM comissao WHERE regra_comissao_id = OLD.id) THEN
        -- Regra usada: parametros congelados. Mudanca = encerrar vigencia e criar nova versao.
        IF (NEW.produto_id, NEW.base_calculo, NEW.tipo_calculo, NEW.percentual, NEW.valor_fixo,
            NEW.quantidade_parcelas, NEW.vigencia_inicio)
           IS DISTINCT FROM
           (OLD.produto_id, OLD.base_calculo, OLD.tipo_calculo, OLD.percentual, OLD.valor_fixo,
            OLD.quantidade_parcelas, OLD.vigencia_inicio) THEN
            RAISE EXCEPTION 'Regra de comissao % ja aplicada: parametros imutaveis (encerre a vigencia e crie nova versao)', OLD.id
                USING ERRCODE = 'restrict_violation';
        END IF;

        IF NEW.vigencia_fim IS DISTINCT FROM OLD.vigencia_fim AND NEW.vigencia_fim IS NOT NULL THEN
            SELECT max(v.data_venda) INTO v_ultima_data
              FROM comissao c JOIN venda v ON v.id = c.venda_id
             WHERE c.regra_comissao_id = OLD.id;
            IF NEW.vigencia_fim < v_ultima_data THEN
                RAISE EXCEPTION 'Vigencia da regra % nao pode terminar em %: ha comissao de venda em %',
                    OLD.id, NEW.vigencia_fim, v_ultima_data
                    USING ERRCODE = 'check_violation';
            END IF;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_regra_comissao_validar
    BEFORE INSERT OR UPDATE ON regra_comissao
    FOR EACH ROW EXECUTE FUNCTION fn_validar_regra_comissao();
