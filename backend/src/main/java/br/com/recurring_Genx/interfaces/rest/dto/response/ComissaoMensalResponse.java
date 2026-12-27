package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.StatusComissao;

/** Comissao de um mes de contrato; {@code valorRecebido} ja desconta os estornos. */
public record ComissaoMensalResponse(
        Long comissaoId,
        Long parcelaId,
        LocalDate dataPrevista,
        BigDecimal valorBase,
        BigDecimal valor,
        BigDecimal valorRecebido,
        StatusComissao status) {
}
