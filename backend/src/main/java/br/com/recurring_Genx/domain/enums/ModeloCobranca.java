package br.com.recurring_Genx.domain.enums;

/**
 * Modelo de cobranca do produto (coluna {@code produto.modelo_cobranca},
 * restrita por {@code ck_produto_modelo_cobranca}).
 */
public enum ModeloCobranca {
    UNICA,
    RECORRENTE,
    INICIAL_RECORRENTE
}
