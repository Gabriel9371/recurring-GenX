package br.com.recurring_Genx.interfaces.rest.dto.request;

import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.StatusVenda;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;

/** Filtros opcionais da pesquisa de vendas (parametros de consulta). */
public record VendaFiltroRequest(
        @Positive Long clienteId,
        @Positive Long produtoId,
        @Positive Long negociacaoId,
        StatusVenda status,
        LocalDate dataVendaDe,
        LocalDate dataVendaAte) {

    @Hidden
    @AssertTrue(message = "dataVendaAte deve ser igual ou posterior a dataVendaDe")
    public boolean isIntervaloValido() {
        return dataVendaDe == null || dataVendaAte == null || !dataVendaAte.isBefore(dataVendaDe);
    }
}
