package br.com.recurring_Genx.application.estorno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EstornoResult(
        Long id,
        Long recebimentoId,
        BigDecimal valor,
        LocalDate dataEstorno,
        String motivo,
        OffsetDateTime criadoEm) {
}
