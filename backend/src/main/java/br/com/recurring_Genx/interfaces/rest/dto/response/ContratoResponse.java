package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import br.com.recurring_Genx.domain.enums.StatusContrato;


public record ContratoResponse(
        Long id,
        Long vendaId,
        Long clienteId,
        String clienteNome,
        Long produtoId,
        String produtoNome,
        StatusContrato status,
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal valorMensalidade,
        Integer diaVencimento,
        String observacao,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
