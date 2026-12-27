package br.com.recurring_Genx.application.estorno;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Estorno parcial ou total de um recebimento. */
public record RegistrarEstornoCommand(
        Long recebimentoId,
        BigDecimal valor,
        LocalDate dataEstorno,
        String motivo) {
}
