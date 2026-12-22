package br.com.recurring_Genx.application.venda;

import java.time.LocalDate;

/**
 * @param dataVenda      dia do aceite do cliente; define a regra de comissao vigente
 * @param dataFechamento dia do registro do fechamento
 */
public record FecharVendaCommand(Long id, LocalDate dataVenda, LocalDate dataFechamento) {
}
