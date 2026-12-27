-- =============================================================================
-- Revisao de integridade (B): validacao dos dados existentes contra as novas regras
--
-- Bloqueantes: violacoes que podem ser corrigidas com a estrutura do esquema
--   inicial; a migration aborta (sem efeito parcial) e lista todas.
-- Avisos: violacoes que so podem ser corrigidas com colunas criadas pela
--   revisao de integridade (ou em registros imutaveis). Os dados sao mantidos,
--   as restricoes entram como NOT VALID (valem para linhas novas/alteradas) e
--   sao emitidos WARNINGs.
-- =============================================================================
DO $$
DECLARE
    v_erros  TEXT[] := '{}';
    v_avisos TEXT[] := '{}';
    v_n      BIGINT;
BEGIN
    -- ---- Bloqueantes ----
    SELECT count(*) INTO v_n FROM regra_comissao r JOIN produto p ON p.id = r.produto_id
     WHERE NOT fn_base_calculo_compativel(p.modelo_cobranca, r.base_calculo);
    IF v_n > 0 THEN v_erros := v_erros || format(
        '%s regra(s) com base de calculo incompativel com o modelo do produto', v_n); END IF;

    SELECT count(*) INTO v_n FROM regra_comissao a JOIN regra_comissao b
        ON a.id < b.id AND a.produto_id = b.produto_id AND a.ativo AND b.ativo
       AND daterange(a.vigencia_inicio, a.vigencia_fim, '[]') && daterange(b.vigencia_inicio, b.vigencia_fim, '[]');
    IF v_n > 0 THEN v_erros := v_erros || format(
        '%s par(es) de regras ativas do mesmo produto com vigencia sobreposta (desative as versoes antigas: ativo = false)', v_n); END IF;

    SELECT count(*) INTO v_n FROM venda v JOIN produto p ON p.id = v.produto_id
     WHERE NOT fn_valores_venda_compativeis(p.modelo_cobranca, v.status, v.valor_unico, v.valor_adesao, v.valor_mensalidade);
    IF v_n > 0 THEN v_erros := v_erros || format(
        '%s venda(s) com valores incompativeis com o modelo de cobranca do produto', v_n); END IF;

    SELECT count(*) INTO v_n FROM venda WHERE status = 'FECHADA' AND data_venda IS NULL;
    IF v_n > 0 THEN v_erros := v_erros || format('%s venda(s) FECHADA sem data_venda', v_n); END IF;

    SELECT count(*) INTO v_n FROM comissao WHERE valor_total <= 0;
    IF v_n > 0 THEN v_erros := v_erros || format('%s comissao(oes) com valor_total <= 0', v_n); END IF;

    SELECT count(*) INTO v_n FROM comissao c
     WHERE (SELECT count(*) FROM parcela_comissao p WHERE p.comissao_id = c.id) <> c.regra_quantidade_parcelas
        OR (SELECT COALESCE(SUM(p.valor), 0) FROM parcela_comissao p WHERE p.comissao_id = c.id) <> c.valor_total
        OR EXISTS (SELECT 1 FROM parcela_comissao p WHERE p.comissao_id = c.id
                    AND (p.numero < 1 OR p.numero > c.regra_quantidade_parcelas));
    IF v_n > 0 THEN v_erros := v_erros || format(
        '%s comissao(oes) com parcelas inconsistentes (quantidade, numeracao 1..N ou soma <> valor_total)', v_n); END IF;

    WITH RECURSIVE cadeia (origem, atual, caminho) AS (
        SELECT id, produto_pai_id, ARRAY[id] FROM produto WHERE produto_pai_id IS NOT NULL
        UNION ALL
        SELECT c.origem, p.produto_pai_id, c.caminho || p.id
          FROM cadeia c JOIN produto p ON p.id = c.atual
         WHERE p.produto_pai_id IS NOT NULL AND NOT p.id = ANY (c.caminho)
    )
    SELECT count(DISTINCT origem) INTO v_n FROM cadeia WHERE atual = origem;
    IF v_n > 0 THEN v_erros := v_erros || format('%s produto(s) em ciclo na hierarquia', v_n); END IF;

    IF cardinality(v_erros) > 0 THEN
        RAISE EXCEPTION E'revisão de integridade não aplicada: dados existentes violam as novas regras:\n - %',
            array_to_string(v_erros, E'\n - ')
            USING ERRCODE = 'check_violation';
    END IF;

    -- ---- Avisos (dados preservados) ----
    SELECT count(*) INTO v_n FROM regra_comissao WHERE produto_id IS NULL;
    IF v_n > 0 THEN v_avisos := v_avisos || format(
        '%s regra(s) sem produto inferivel (ids: %s): nao podem gerar comissoes ate receberem produto_id',
        v_n, (SELECT string_agg(id::text, ',' ORDER BY id) FROM regra_comissao WHERE produto_id IS NULL)); END IF;

    SELECT count(*) INTO v_n FROM comissao c JOIN venda v ON v.id = c.venda_id WHERE v.status <> 'FECHADA';
    IF v_n > 0 THEN v_avisos := v_avisos || format(
        '%s comissao(oes) ATIVA em venda nao FECHADA: revisar e cancelar com motivo', v_n); END IF;

    SELECT count(*) INTO v_n FROM contrato ct JOIN venda v ON v.id = ct.venda_id
     WHERE v.status <> 'FECHADA' AND ct.status <> 'CANCELADO';
    IF v_n > 0 THEN v_avisos := v_avisos || format(
        '%s contrato(s) nao cancelado(s) em venda nao FECHADA: revisar', v_n); END IF;

    SELECT count(*) INTO v_n FROM contrato ct JOIN venda v ON v.id = ct.venda_id JOIN produto p ON p.id = v.produto_id
     WHERE p.modelo_cobranca = 'UNICA';
    IF v_n > 0 THEN v_avisos := v_avisos || format('%s contrato(s) de produto com cobranca UNICA: revisar', v_n); END IF;

    SELECT count(*) INTO v_n FROM contrato WHERE status IN ('ATIVO', 'SUSPENSO');
    IF v_n > 0 THEN v_avisos := v_avisos || format(
        '%s contrato(s) ATIVO/SUSPENSO sem dia_vencimento: informar antes da proxima alteracao', v_n); END IF;

    SELECT count(*) INTO v_n FROM historico_contrato h JOIN renovacao r ON r.id = h.renovacao_id
     WHERE r.contrato_id <> h.contrato_id;
    IF v_n > 0 THEN v_avisos := v_avisos || format(
        '%s historico(s) apontando para renovacao de outro contrato (imutaveis; mantidos)', v_n); END IF;

    IF cardinality(v_avisos) > 0 THEN
        RAISE WARNING E'revisão de integridade aplicada com pendencias nos dados existentes:\n - %',
            array_to_string(v_avisos, E'\n - ');
    END IF;
END;
$$;
