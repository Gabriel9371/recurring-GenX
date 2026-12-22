package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.time.OffsetDateTime;

import br.com.recurring_Genx.domain.enums.TipoPessoa;


public record ClienteResponse(
        Long id,
        TipoPessoa tipoPessoa,
        String nome,
        String documento,
        String email,
        String telefone,
        String observacao,
        boolean ativo,
        OffsetDateTime inativadoEm,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
