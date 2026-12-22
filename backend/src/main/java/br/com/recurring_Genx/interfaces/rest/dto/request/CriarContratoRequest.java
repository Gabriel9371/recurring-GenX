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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cria o contrato (PENDENTE) de uma venda FECHADA. Datas e valores sao opcionais. */
public record CriarContratoRequest(
        @NotNull @Positive Long vendaId,
        LocalDate dataInicio,
        LocalDate dataFim,
        @DecimalMin("0.00") @Digits(integer = DIGITOS_INTEIROS_MONETARIOS, fraction = DIGITOS_DECIMAIS_MONETARIOS)
        BigDecimal valorMensalidade,
        @Min(1) @Max(31) Integer diaVencimento,
        @Size(max = TEXTO_LONGO) String observacao,
        @Size(max = TEXTO_LONGO) String motivo) {

    /** Mesmo intervalo de {@code ck_contrato_periodo}, antecipado para responder 400. */
    @JsonIgnore
    @Hidden
    @AssertTrue(message = "dataFim deve ser igual ou posterior a dataInicio")
    public boolean isPeriodoValido() {
        return dataInicio == null || dataFim == null || !dataFim.isBefore(dataInicio);
    }
}
