package br.com.recurring_Genx.application.venda;

/** A observacao e livre em qualquer estado da venda. */
public record AtualizarObservacaoVendaCommand(Long id, String observacao) {
}
