package br.com.recurring_Genx.application.negociacao;

import java.time.LocalDate;

public record CriarNegociacaoCommand(Long clienteId, String titulo, String descricao, LocalDate dataInicio) {
}
