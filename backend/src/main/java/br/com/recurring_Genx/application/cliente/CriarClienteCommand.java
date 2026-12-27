package br.com.recurring_Genx.application.cliente;

import br.com.recurring_Genx.domain.enums.TipoPessoa;

/** Dados de entrada do cadastro de cliente. O documento pode vir com mascara. */
public record CriarClienteCommand(
        TipoPessoa tipoPessoa,
        String nome,
        String documento,
        String email,
        String telefone,
        String observacao) {
}
