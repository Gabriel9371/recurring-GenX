package br.com.recurring_Genx.application.venda;

import java.math.BigDecimal;

/**
 * Dados de entrada de uma nova venda, que nasce em EM_NEGOCIACAO. A negociacao e
 * opcional. Os valores devem corresponder ao modelo de cobranca do produto (regra
 * do banco), com no maximo duas casas decimais.
 */
public record CriarVendaCommand(
        Long clienteId,
        Long produtoId,
        Long negociacaoId,
        BigDecimal valorUnico,
        BigDecimal valorAdesao,
        BigDecimal valorMensalidade,
        String observacao) {
}
