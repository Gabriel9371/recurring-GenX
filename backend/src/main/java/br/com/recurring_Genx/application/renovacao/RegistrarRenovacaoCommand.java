package br.com.recurring_Genx.application.renovacao;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Renovacao de um contrato. O numero e atribuido pelo service (sequencial por
 * contrato) e a mensalidade anterior e a vigente no contrato no momento da renovacao.
 *
 * @param periodoFim           opcional (periodo em aberto); passa a ser o fim do contrato
 * @param valorMensalidadeNovo opcional; se informado, passa a ser a mensalidade do contrato
 * @param motivo               opcional; gravado no historico (padrao "Renovacao N")
 */
public record RegistrarRenovacaoCommand(
        Long contratoId,
        LocalDate dataRenovacao,
        LocalDate periodoInicio,
        LocalDate periodoFim,
        BigDecimal valorMensalidadeNovo,
        String observacao,
        String motivo) {
}
