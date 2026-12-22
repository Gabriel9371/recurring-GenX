package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ParcelaComissaoResult(
        Long id,
        int numero,
        BigDecimal valor,
        LocalDate dataPrevistaPagamento) {
}
