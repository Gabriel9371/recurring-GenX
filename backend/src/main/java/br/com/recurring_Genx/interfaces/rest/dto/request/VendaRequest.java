package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_DECIMAIS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_INTEIROS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dados comerciais da venda, na criacao e na atualizacao (permitida so em
 * EM_NEGOCIACAO). Quais valores sao exigidos depende do modelo de cobranca do
 * produto: essa regra e do service e do banco.
 */
public record VendaRequest(
        @NotNull @Positive Long clienteId,
        @NotNull @Positive Long produtoId,
        @Positive Long negociacaoId,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal valorUnico,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal valorAdesao,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal valorMensalidade,
        @Size(max = TEXTO_LONGO) String observacao) {
}
