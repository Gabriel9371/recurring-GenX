package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * @param totalEstornado soma dos estornos deste recebimento
 * @param valorLiquido   valor - totalEstornado; tambem e o saldo ainda estornavel
 */
public record RecebimentoResult(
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
