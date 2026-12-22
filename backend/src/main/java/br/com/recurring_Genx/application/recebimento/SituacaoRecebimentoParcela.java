package br.com.recurring_Genx.application.recebimento;

/**
 * Situacao financeira derivada dos valores da parcela. Calculada a cada consulta,
 * nunca persistida: nao e um estado do dominio.
 */
public enum SituacaoRecebimentoParcela {

    /** Nada recebido (ou tudo estornado). */
    EM_ABERTO,

    /** Recebido liquido maior que zero e menor que o valor da parcela. */
    PARCIALMENTE_RECEBIDA,

    /** Recebido liquido igual ao valor da parcela. */
    QUITADA
}
