package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.entity.ParcelaComissao;
import br.com.recurring_Genx.domain.entity.Recebimento;

/**
 * Conversao explicita de {@link Recebimento} em Result. Os totais chegam prontos
 * (calculados pelo service com {@link CalculoFinanceiro}). Le a parcela: chame na
 * transacao, com ela carregada.
 */
final class RecebimentoMapper {

    private RecebimentoMapper() {
    }

    static RecebimentoResult paraResult(Recebimento recebimento, BigDecimal totalEstornado,
            BigDecimal valorLiquido) {
        ParcelaComissao parcela = recebimento.getParcelaComissao();
        return new RecebimentoResult(
                recebimento.getId(),
                parcela.getId(),
                parcela.getNumero(),
                parcela.getComissao().getId(),
                recebimento.getValor(),
                recebimento.getDataRecebimento(),
                recebimento.getObservacao(),
                totalEstornado,
                valorLiquido,
                recebimento.getCriadoEm());
    }
}
