package br.com.recurring_Genx.application.contrato;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Substitui os campos mutaveis do contrato. Venda (fixa) e status
 * ({@link AlterarStatusContratoCommand}) nao fazem parte. Mudar so a observacao
 * nao gera historico (regra do trigger).
 *
 * @param motivo opcional; gravado no historico se algum campo rastreado mudar
 */
public record AtualizarContratoCommand(
        Long id,
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal valorMensalidade,
        Integer diaVencimento,
        String observacao,
        String motivo) {
}
