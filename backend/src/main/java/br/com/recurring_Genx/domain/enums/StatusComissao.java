package br.com.recurring_Genx.domain.enums;

/**
 * Estado da comissao (coluna {@code comissao.status}, restrita por
 * {@code ck_comissao_status}). CANCELADA e definitivo ({@code tg_comissao_validar}).
 */
public enum StatusComissao {
    ATIVA,
    CANCELADA
}
