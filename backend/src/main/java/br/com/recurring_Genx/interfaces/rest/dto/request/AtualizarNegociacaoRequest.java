package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Substitui titulo, descricao e data de inicio. O cliente da negociacao nao muda. */
public record AtualizarNegociacaoRequest(
        @NotBlank @Size(max = 200) String titulo,
        @Size(max = TEXTO_LONGO) String descricao,
        @NotNull LocalDate dataInicio) {
}
