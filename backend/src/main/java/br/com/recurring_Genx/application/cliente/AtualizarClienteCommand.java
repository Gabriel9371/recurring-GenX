package br.com.recurring_Genx.application.cliente;

import br.com.recurring_Genx.domain.enums.TipoPessoa;

/**
 * Substitui os dados cadastrais do cliente. A situacao (ativo/inativo) nao faz
 * parte do cadastro: muda apenas por ativar/inativar.
 */
public record AtualizarClienteCommand(
        Long id,
        TipoPessoa tipoPessoa,
        String nome,
        String documento,
        String email,
        String telefone,
        String observacao) {
}
