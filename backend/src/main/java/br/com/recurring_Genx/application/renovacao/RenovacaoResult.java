package br.com.recurring_Genx.application.renovacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record RenovacaoResult(
        Long id,
        Long contratoId,
        int numero,
        LocalDate dataRenovacao,
        LocalDate periodoInicio,
        LocalDate periodoFim,
        BigDecimal valorMensalidadeAnterior,
        BigDecimal valorMensalidadeNovo,
        String observacao,
        OffsetDateTime criadoEm) {
}
