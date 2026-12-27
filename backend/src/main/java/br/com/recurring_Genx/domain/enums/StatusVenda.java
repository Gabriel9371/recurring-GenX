package br.com.recurring_Genx.domain.enums;

/**
 * Estado da venda (coluna {@code venda.status}, restrita por {@code ck_venda_status}).
 *
 * <p>Transicoes aceitas pelo banco ({@code tg_venda_validar}): EM_NEGOCIACAO para
 * FECHADA, PERDIDA ou CANCELADA; FECHADA para CANCELADA. CANCELADA e PERDIDA sao finais.
 */
public enum StatusVenda {
    EM_NEGOCIACAO,
    FECHADA,
    CANCELADA,
    PERDIDA
}
