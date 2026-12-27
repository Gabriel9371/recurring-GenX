package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados da categoria, na criacao e na atualizacao (substituicao completa). */
public record CategoriaRequest(
        @NotBlank @Size(max = 100) String nome,
        @Size(max = TEXTO_LONGO) String descricao) {
}
