package br.com.recurring_Genx.interfaces.rest.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record FecharVendaRequest(
        @NotNull LocalDate dataVenda,
        @NotNull LocalDate dataFechamento) {
}
