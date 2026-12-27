package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Parcela de comissao ativa com a venda de origem e o que falta receber. */
public record ParcelaCarteiraResult(
        Long parcelaId,
        Long comissaoId,
        Long vendaId,
        Long clienteId,
        String clienteNome,
        String produtoNome,
        int numero,
        int totalParcelas,
        boolean mensal,
        LocalDate dataPrevista,
        BigDecimal valor,
        BigDecimal valorRecebido,
        BigDecimal saldo,
        SituacaoRecebimentoParcela situacao,
        boolean atrasada) {
}
