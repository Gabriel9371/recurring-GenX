package br.com.recurring_Genx.application.cliente;

import java.time.OffsetDateTime;

import br.com.recurring_Genx.domain.enums.TipoPessoa;

public record ClienteResult(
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
