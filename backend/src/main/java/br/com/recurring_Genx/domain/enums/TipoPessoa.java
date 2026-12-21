package br.com.recurring_Genx.domain.enums;

/**
 * Tipo de pessoa do cliente. Persistido pelo nome (coluna {@code cliente.tipo_pessoa},
 * restrita a 'FISICA' e 'JURIDICA' por {@code ck_cliente_tipo_pessoa}).
 */
public enum TipoPessoa {
    FISICA,
    JURIDICA
}
