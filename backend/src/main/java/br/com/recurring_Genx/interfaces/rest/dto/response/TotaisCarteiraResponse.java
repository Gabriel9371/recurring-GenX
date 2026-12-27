package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;

/** Totais da pesquisa de parcelas, somando todas as paginas. */
public record TotaisCarteiraResponse(BigDecimal valor, BigDecimal valorRecebido, BigDecimal saldo) {
}
