package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import br.com.recurring_Genx.domain.enums.TipoPessoa;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados do cliente, na criacao e na atualizacao (substituicao completa). O documento
 * pode vir com mascara (ate 20 caracteres); o service guarda so letras e digitos.
 */
public record ClienteRequest(
        @NotNull TipoPessoa tipoPessoa,
        @NotBlank @Size(max = 200) String nome,
        @Size(max = 20) String documento,
        @Email @Size(max = 254) String email,
        @Size(max = 20) String telefone,
        @Size(max = TEXTO_LONGO) String observacao) {
}
