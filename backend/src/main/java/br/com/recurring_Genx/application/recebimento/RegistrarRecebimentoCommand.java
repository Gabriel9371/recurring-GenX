package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Recebimento (parcial ou integral) de uma parcela de comissao. */
public record RegistrarRecebimentoCommand(
        Long parcelaComissaoId,
        BigDecimal valor,
        LocalDate dataRecebimento,
        String observacao) {
}
