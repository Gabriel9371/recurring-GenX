package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;


public record NegociacaoResponse(
        Long id,
        Long clienteId,
        String clienteNome,
        String titulo,
        String descricao,
        LocalDate dataInicio,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
