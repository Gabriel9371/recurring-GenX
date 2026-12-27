package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.StatusComissao;

/** Comissao de um mes de contrato: sempre com uma unica parcela. */
public record ComissaoMensalResult(
        Long comissaoId,
        Long parcelaId,
        LocalDate dataPrevista,
        BigDecimal valorBase,
        BigDecimal valor,
        BigDecimal valorRecebido,
        StatusComissao status) {
}
