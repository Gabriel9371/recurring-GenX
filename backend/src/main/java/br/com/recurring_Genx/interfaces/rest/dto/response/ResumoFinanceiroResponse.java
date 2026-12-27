package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resumo das comissoes hoje; {@code proximaData} e nula se nada esta previsto de hoje em diante. */
public record ResumoFinanceiroResponse(
        BigDecimal totalAReceber,
        BigDecimal valorAtrasado,
        long parcelasAtrasadas,
        LocalDate proximaData,
        BigDecimal valorProximaData,
        BigDecimal recebidoNoMes) {
}
