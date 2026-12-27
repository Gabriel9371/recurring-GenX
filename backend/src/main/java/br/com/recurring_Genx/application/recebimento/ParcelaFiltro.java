package br.com.recurring_Genx.application.recebimento;

import java.time.LocalDate;

/** Filtros opcionais (nulo = sem filtro). Periodo sobre a data prevista, limites inclusivos. */
public record ParcelaFiltro(
        Long clienteId,
        FiltroSituacaoParcela situacao,
        LocalDate dataPrevistaDe,
        LocalDate dataPrevistaAte) {
}
