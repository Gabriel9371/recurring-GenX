package br.com.recurring_Genx.interfaces.rest.dto.request;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Filtros opcionais da pesquisa de negociacoes: cliente e parte do titulo. */
public record NegociacaoFiltroRequest(
        @Positive Long clienteId,
        @Size(max = 200) String titulo) {
}
