package br.com.recurring_Genx.interfaces.rest.dto.response;


/** Resultado do fechamento: a venda FECHADA e a comissao gerada na mesma transacao. */
public record VendaFechadaResponse(
        VendaResponse venda,
        ComissaoResponse comissao) {
}
