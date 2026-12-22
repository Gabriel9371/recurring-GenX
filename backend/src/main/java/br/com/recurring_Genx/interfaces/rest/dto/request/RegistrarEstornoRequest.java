package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_DECIMAIS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_INTEIROS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** O limite pelo valor ainda nao estornado e conferido pelo service, sob lock, e pelo banco. */
public record RegistrarEstornoRequest(
        @NotNull @Positive Long recebimentoId,
        @NotNull @DecimalMin(value = "0.00", inclusive = false)
        @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS) BigDecimal valor,
        @NotNull LocalDate dataEstorno,
        @NotBlank @Size(max = TEXTO_LONGO) String motivo) {
}
