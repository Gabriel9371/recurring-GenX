package br.com.recurring_Genx.application.venda;

import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.StatusVenda;

/** Filtros opcionais da pesquisa de vendas (nulo = sem filtro). Periodo sobre a data da venda. */
public record VendaFiltro(
        Long clienteId,
        Long produtoId,
        Long negociacaoId,
        StatusVenda status,
        LocalDate dataVendaDe,
        LocalDate dataVendaAte) {

    public static VendaFiltro semFiltros() {
        return new VendaFiltro(null, null, null, null, null, null);
    }
}
