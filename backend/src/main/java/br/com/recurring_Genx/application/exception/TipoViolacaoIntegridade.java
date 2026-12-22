package br.com.recurring_Genx.application.exception;

/**
 * Categoria de uma violacao de integridade detectada pelo PostgreSQL, derivada
 * do SQLSTATE (classe 23).
 */
public enum TipoViolacaoIntegridade {

    /** 23505 - valor duplicado em restricao UNIQUE ou indice unico. */
    UNICIDADE,

    /**
     * 23503 - referencia a registro inexistente; 23001 com constraint - exclusao de
     * registro referenciado por FK {@code ON DELETE RESTRICT}.
     */
    REFERENCIA,

    /** 23514 - CHECK ou validacao de trigger que recusou os dados. */
    VALIDACAO,

    /** 23502 - campo obrigatorio nao informado. */
    OBRIGATORIO,

    /** 23P01 - exclusion constraint (ex.: vigencias sobrepostas). */
    CONFLITO,

    /** 23001 sem constraint - operacao bloqueada por trigger (registro preservado ou imutavel). */
    OPERACAO_NAO_PERMITIDA
}
