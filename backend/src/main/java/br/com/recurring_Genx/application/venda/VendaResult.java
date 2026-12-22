package br.com.recurring_Genx.application.venda;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import br.com.recurring_Genx.domain.enums.StatusVenda;

public record VendaResult(
        Long id,
        Long clienteId,
        String clienteNome,
        Long produtoId,
        String produtoNome,
        Long negociacaoId,
        StatusVenda status,
        BigDecimal valorUnico,
        BigDecimal valorAdesao,
        BigDecimal valorMensalidade,
        LocalDate dataVenda,
        LocalDate dataFechamento,
        LocalDate dataCancelamento,
        String motivoCancelamento,
        String observacao,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
