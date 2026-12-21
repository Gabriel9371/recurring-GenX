package br.com.recurring_Genx.domain.enums;

/**
 * Estado do contrato (coluna {@code contrato.status}, restrita por
 * {@code ck_contrato_status}; tambem usado em {@code historico_contrato}).
 */
public enum StatusContrato {
    PENDENTE,
    ATIVO,
    SUSPENSO,
    CANCELADO
}
