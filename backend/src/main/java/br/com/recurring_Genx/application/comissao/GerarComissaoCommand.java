package br.com.recurring_Genx.application.comissao;

/**
 * Gera a comissao de uma venda FECHADA. A regra aplicada nao e informada: e sempre a
 * regra persistida, ativa e vigente para o produto na data da venda.
 */
public record GerarComissaoCommand(Long vendaId) {
}
