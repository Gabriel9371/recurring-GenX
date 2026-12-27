package br.com.recurring_Genx.application.recebimento;

/** Filtro da pesquisa de parcelas pelo que falta receber. */
public enum FiltroSituacaoParcela {

    /** Com saldo, inclusive as atrasadas. */
    A_RECEBER,

    /** Com saldo e data prevista anterior a hoje. */
    ATRASADA,

    /** Quitada. */
    RECEBIDA
}
