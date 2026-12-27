package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;


public record EstornoResponse(
        Long id,
        Long recebimentoId,
        BigDecimal valor,
        LocalDate dataEstorno,
        String motivo,
        OffsetDateTime criadoEm) {
}
