package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;


public record ParcelaComissaoResponse(
        Long id,
        int numero,
        BigDecimal valor,
        LocalDate dataPrevistaPagamento) {
}
