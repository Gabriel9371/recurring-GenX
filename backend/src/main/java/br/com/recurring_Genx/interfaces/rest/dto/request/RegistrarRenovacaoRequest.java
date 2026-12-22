package br.com.recurring_Genx.interfaces.rest.dto.request;

import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_DECIMAIS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.DIGITOS_INTEIROS_MONETARIOS;
import static br.com.recurring_Genx.interfaces.rest.dto.request.LimitesCampos.TEXTO_LONGO;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Renovacao de contrato. O numero e a mensalidade anterior sao definidos pelo service;
 * o fim do periodo e a nova mensalidade (se informada) passam a valer no contrato.
 */
public record RegistrarRenovacaoRequest(
        @NotNull @Positive Long contratoId,
        @NotNull LocalDate dataRenovacao,
        @NotNull LocalDate periodoInicio,
        LocalDate periodoFim,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal valorMensalidadeNovo,
        @Size(max = TEXTO_LONGO) String observacao,
        @Size(max = TEXTO_LONGO) String motivo) {

    /** Mesmo intervalo de {@code ck_renovacao_periodo}, antecipado para responder 400. */
    @JsonIgnore
    @Hidden
    @AssertTrue(message = "periodoFim deve ser igual ou posterior a periodoInicio")
    public boolean isPeriodoValido() {
        return periodoInicio == null || periodoFim == null || !periodoFim.isBefore(periodoInicio);
    }
}
