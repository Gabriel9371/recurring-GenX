package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;

/** Receita por mes dos contratos ATIVOS e a comissao mensal que ela rende pelas regras atuais. */
public record RecorrenciaResponse(long contratosAtivos, BigDecimal mensalidades, BigDecimal comissaoMensal) {
}
