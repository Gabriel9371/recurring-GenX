package br.com.recurring_Genx.application.contrato;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import br.com.recurring_Genx.domain.enums.StatusContrato;

/** Linha do historico gerada pelo banco: estado completo anterior/novo dos campos rastreados. */
public record HistoricoContratoResult(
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
