package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import br.com.recurring_Genx.domain.enums.StatusContrato;

/** Evento do historico, gerado pelo banco a cada mudanca rastreada do contrato. */
public record HistoricoContratoResponse(
        Long id,
        Long contratoId,
        Long renovacaoId,
        String descricao,
        String motivo,
        OffsetDateTime ocorridoEm,
        StatusContrato statusAnterior,
        StatusContrato statusNovo,
        BigDecimal valorMensalidadeAnterior,
        BigDecimal valorMensalidadeNovo,
        Integer diaVencimentoAnterior,
        Integer diaVencimentoNovo,
        LocalDate dataInicioAnterior,
        LocalDate dataInicioNovo,
        LocalDate dataFimAnterior,
        LocalDate dataFimNovo) {
}
