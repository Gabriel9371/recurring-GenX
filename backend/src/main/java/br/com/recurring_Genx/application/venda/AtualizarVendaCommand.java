package br.com.recurring_Genx.application.venda;

import java.math.BigDecimal;

/**
 * Substitui os dados comerciais da venda (cliente, produto, negociacao, valores) e a
 * observacao. So e aceito em EM_NEGOCIACAO; depois disso, apenas a observacao muda
 * ({@link AtualizarObservacaoVendaCommand}). {@code negociacaoId} nulo desvincula.
 */
public record AtualizarVendaCommand(
        Long id,
        Long clienteId,
        Long produtoId,
        Long negociacaoId,
        BigDecimal valorUnico,
        BigDecimal valorAdesao,
        BigDecimal valorMensalidade,
        String observacao) {
}
