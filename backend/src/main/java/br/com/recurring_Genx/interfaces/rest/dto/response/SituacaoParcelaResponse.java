package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;

import br.com.recurring_Genx.application.recebimento.SituacaoRecebimentoParcela;


public record SituacaoParcelaResponse(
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
