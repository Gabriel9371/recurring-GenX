package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;


public record RecebimentoResponse(
        Long id,
        Long parcelaComissaoId,
        int parcelaNumero,
        Long comissaoId,
        BigDecimal valor,
        LocalDate dataRecebimento,
        String observacao,
        BigDecimal totalEstornado,
        BigDecimal valorLiquido,
        OffsetDateTime criadoEm) {
}
