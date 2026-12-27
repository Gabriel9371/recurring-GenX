package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import jakarta.validation.constraints.Size;

/** Nova observacao (nula ou vazia limpa). */
public record ObservacaoRequest(@Size(max = TEXTO_LONGO) String observacao) {
}
