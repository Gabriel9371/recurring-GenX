package br.com.recurring_Genx.interfaces.rest.dto.request;

import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.StatusContrato;
import jakarta.validation.constraints.Positive;

/** Filtros opcionais da pesquisa de contratos. */
public record ContratoFiltroRequest(
        @Positive Long clienteId,
        StatusContrato status,
        LocalDate dataFimAte) {
}
