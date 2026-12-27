package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;

/** Totais de uma pesquisa de parcelas, somando todas as paginas. */
public record TotaisCarteiraResult(BigDecimal valor, BigDecimal valorRecebido, BigDecimal saldo) {
}
