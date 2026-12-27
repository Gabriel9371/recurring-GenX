package br.com.recurring_Genx.application.comissao;

import java.time.LocalDate;

public record CancelarComissaoCommand(Long id, LocalDate dataCancelamento, String motivo) {
}
