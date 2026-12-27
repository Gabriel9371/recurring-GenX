package br.com.recurring_Genx.application.negociacao;

import java.time.LocalDate;

/** O cliente nao muda: ele ancora a FK composta das vendas vinculadas. */
public record AtualizarNegociacaoCommand(Long id, String titulo, String descricao, LocalDate dataInicio) {
}
