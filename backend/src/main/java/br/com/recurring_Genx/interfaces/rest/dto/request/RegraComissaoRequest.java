package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_DECIMAIS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_INTEIROS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados da regra de comissao, na criacao e na atualizacao (substituicao completa).
 * {@code percentual} vai de 0 a 100 e so acompanha o tipo PERCENTUAL; {@code valorFixo},
 * o tipo VALOR_FIXO. {@code recorrente} (padrao: false) gera uma comissao por mes de contrato
 * ativo e exige base MENSALIDADE e uma parcela. O teto de parcelas e da API: o banco so exige ao menos uma.
 */
public record RegraComissaoRequest(
        @NotBlank @Size(max = 150) String nome,
        @Size(max = TEXTO_LONGO) String descricao,
        @NotNull BaseCalculoComissao baseCalculo,
        @NotNull TipoCalculoComissao tipoCalculo,
        @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") @Digits(integer = 3, fraction = 4)
        BigDecimal percentual,
        @DecimalMin("0.01") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal valorFixo,
        @NotNull @Min(1) @Max(120) Integer quantidadeParcelas,
        @NotNull LocalDate vigenciaInicio,
        LocalDate vigenciaFim,
        Boolean recorrente) {
}
