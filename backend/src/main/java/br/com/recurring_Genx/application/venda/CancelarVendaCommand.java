package br.com.recurring_Genx.application.venda;

import java.time.LocalDate;

public record CancelarVendaCommand(Long id, LocalDate dataCancelamento, String motivo) {
}
