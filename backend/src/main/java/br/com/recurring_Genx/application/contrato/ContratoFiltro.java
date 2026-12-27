package br.com.recurring_Genx.application.contrato;

import br.com.recurring_Genx.domain.enums.StatusContrato;

/** Filtros opcionais da pesquisa de contratos (nulo = sem filtro). */
public record ContratoFiltro(Long clienteId, StatusContrato status) {
}
