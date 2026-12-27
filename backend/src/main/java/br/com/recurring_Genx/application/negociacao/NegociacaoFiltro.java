package br.com.recurring_Genx.application.negociacao;

/** Filtros opcionais (nulo ou vazio = sem filtro). Titulo: busca parcial sem diferenciar maiusculas. */
public record NegociacaoFiltro(Long clienteId, String titulo) {
}
