package br.com.recurring_Genx.domain.enums;

/**
 * Valor negociado da venda que serve de base para a comissao (coluna
 * {@code regra_comissao.base_calculo}, restrita por {@code ck_regra_comissao_base_calculo}).
 */
public enum BaseCalculoComissao {
    VALOR_UNICO,
    ADESAO,
    MENSALIDADE
}
