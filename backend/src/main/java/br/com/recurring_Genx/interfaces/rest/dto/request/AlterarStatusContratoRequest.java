package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import br.com.recurring_Genx.domain.enums.StatusContrato;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** O motivo, opcional, vai para o historico gerado pelo banco. */
public record AlterarStatusContratoRequest(
        @NotNull StatusContrato status,
        @Size(max = TEXTO_LONGO) String motivo) {
}
