package br.com.recurring_Genx.application.contrato;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cria o contrato PENDENTE de uma venda FECHADA de produto recorrente. Os demais
 * dados sao opcionais e entram no historico de criacao.
 *
 * @param motivo opcional; gravado no historico de criacao
 */
public record CriarContratoCommand(
        Long vendaId,
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal valorMensalidade,
        Integer diaVencimento,
        String observacao,
        String motivo) {
}
