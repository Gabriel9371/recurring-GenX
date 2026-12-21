-- =============================================================================
-- Recurring GenX - Funcoes utilitarias de auditoria e preservacao
--
-- Convencoes:
--   * Identificadores BIGINT (identity).
--   * Dinheiro NUMERIC(12,2); percentuais NUMERIC(7,4) na escala 0-100
--     (ex.: 12,5% = 12.5000).
--   * Datas comerciais DATE; auditoria TIMESTAMPTZ.
--   * Enumeracoes como VARCHAR + CHECK (compativel com @Enumerated(STRING)).
--   * FKs com ON DELETE RESTRICT: nada que tenha historico associado pode ser
--     apagado fisicamente. Registros financeiros e de historico sao imutaveis
--     (protegidos por trigger).
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Funcoes utilitarias
-- -----------------------------------------------------------------------------

-- Mantem atualizado_em em dia em qualquer UPDATE.
CREATE FUNCTION fn_definir_atualizado_em() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    NEW.atualizado_em := now();
    RETURN NEW;
END;
$$;

-- Impede DELETE (registros comerciais preservados; use status/inativacao).
CREATE FUNCTION fn_impedir_exclusao() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Exclusao fisica nao permitida em %', TG_TABLE_NAME
        USING ERRCODE = 'restrict_violation';
END;
$$;

-- Impede UPDATE e DELETE (registros financeiros e de historico sao imutaveis).
CREATE FUNCTION fn_impedir_alteracao() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Registros de % sao imutaveis (operacao % nao permitida)', TG_TABLE_NAME, TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$;
