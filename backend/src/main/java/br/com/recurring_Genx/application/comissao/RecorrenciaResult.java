package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;

/** Receita por mes dos contratos ATIVOS e a comissao mensal que ela rende pelas regras atuais. */
public record RecorrenciaResult(long contratosAtivos, BigDecimal mensalidades, BigDecimal comissaoMensal) {
}
