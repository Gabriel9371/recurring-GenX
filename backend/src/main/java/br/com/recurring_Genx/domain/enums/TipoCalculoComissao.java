package br.com.recurring_Genx.domain.enums;

/**
 * Forma de calculo da comissao (coluna {@code regra_comissao.tipo_calculo},
 * restrita por {@code ck_regra_comissao_tipo_calculo}).
 */
public enum TipoCalculoComissao {
    VALOR_INTEGRAL,
    PERCENTUAL,
    VALOR_FIXO
}
