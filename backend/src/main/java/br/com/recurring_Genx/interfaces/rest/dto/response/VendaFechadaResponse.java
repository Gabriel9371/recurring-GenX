package br.com.recurring_Genx.interfaces.rest.dto.response;


/** A venda FECHADA e a comissao do fechamento, nula quando o produto so tem comissao mensal. */
public record VendaFechadaResponse(
        VendaResponse venda,
        ComissaoResponse comissao) {
}
