package br.com.recurring_Genx.application.negociacao;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record NegociacaoResult(
        Long id,
        Long clienteId,
        String clienteNome,
        String titulo,
        String descricao,
        LocalDate dataInicio,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
