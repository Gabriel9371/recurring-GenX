package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;

/**
 * Posicao financeira de uma parcela no momento da consulta.
 *
 * @param valorRecebidoLiquido totalRecebido - totalEstornado
 * @param saldoRestante        valorParcela - valorRecebidoLiquido
 */
public record SituacaoParcelaResult(
        Long parcelaComissaoId,
        Long comissaoId,
        int numero,
        BigDecimal valorParcela,
        BigDecimal totalRecebido,
        BigDecimal totalEstornado,
        BigDecimal valorRecebidoLiquido,
        BigDecimal saldoRestante,
        SituacaoRecebimentoParcela situacao) {
}
