package br.com.recurring_Genx.application.venda;

import br.com.recurring_Genx.application.comissao.ComissaoResult;

/**
 * Resultado do fechamento: a venda FECHADA e a comissao gerada na mesma transacao, nula
 * quando o produto so tem comissao mensal.
 */
public record VendaFechadaResult(VendaResult venda, ComissaoResult comissao) {
}
