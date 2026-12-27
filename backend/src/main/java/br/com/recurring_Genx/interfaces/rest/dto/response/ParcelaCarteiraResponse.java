package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.recurring_Genx.application.recebimento.SituacaoRecebimentoParcela;

/** Parcela de comissao ativa; {@code mensal} indica a comissao de um mes de contrato. */
public record ParcelaCarteiraResponse(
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
