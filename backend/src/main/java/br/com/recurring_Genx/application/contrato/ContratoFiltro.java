package br.com.recurring_Genx.application.contrato;

import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.StatusContrato;

/**
 * Filtros opcionais da pesquisa de contratos (nulo = sem filtro). {@code dataFimAte} traz os
 * que terminam ate a data, inclusive os que ja passaram do fim; sem fim, nao entra.
 */
public record ContratoFiltro(Long clienteId, StatusContrato status, LocalDate dataFimAte) {
}
