package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_DECIMAIS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_INTEIROS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.enums.ModeloCobranca;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dados do produto, na criacao e na atualizacao (substituicao completa). Quais precos
 * sao aceitos depende do modelo de cobranca: essa regra e do banco.
 */
public record ProdutoRequest(
        @NotNull @Positive Long categoriaId,
        @Positive Long produtoPaiId,
        @NotBlank @Size(max = 150) String nome,
        @Size(max = TEXTO_LONGO) String descricao,
        @NotNull ModeloCobranca modeloCobranca,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal precoPadraoUnico,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal precoPadraoAdesao,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal precoPadraoMensalidade) {
}
