package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cancelamento de venda ou de comissao: data e motivo sao obrigatorios nos dois. */
public record CancelamentoRequest(
        @NotNull LocalDate dataCancelamento,
        @NotBlank @Size(max = TEXTO_LONGO) String motivo) {
}
