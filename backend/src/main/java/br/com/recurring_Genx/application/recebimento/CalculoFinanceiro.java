package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;

import br.com.recurring_Genx.application.exception.RegraNegocioException;

/**
 * Calculos financeiros compartilhados por recebimentos e estornos, em um so lugar.
 * Mesma definicao de {@code fn_valor_recebido_parcela}: recebido liquido =
 * recebimentos - estornos.
 */
public final class CalculoFinanceiro {

    private CalculoFinanceiro() {
    }

    /** Valor liquido: bruto menos estornado. Tambem e o saldo estornavel de um recebimento. */
    public static BigDecimal liquido(BigDecimal bruto, BigDecimal estornado) {
        return bruto.subtract(estornado);
    }

    static SituacaoParcelaResult situacaoParcela(Long parcelaId, Long comissaoId, int numero,
            BigDecimal valorParcela, BigDecimal totalRecebido, BigDecimal totalEstornado) {
        BigDecimal recebidoLiquido = liquido(totalRecebido, totalEstornado);
        BigDecimal saldo = valorParcela.subtract(recebidoLiquido);
        SituacaoRecebimentoParcela situacao = recebidoLiquido.signum() == 0
                ? SituacaoRecebimentoParcela.EM_ABERTO
                : saldo.signum() == 0 ? SituacaoRecebimentoParcela.QUITADA
                        : SituacaoRecebimentoParcela.PARCIALMENTE_RECEBIDA;
        return new SituacaoParcelaResult(parcelaId, comissaoId, numero, valorParcela, totalRecebido,
                totalEstornado, recebidoLiquido, saldo, situacao);
    }

    /**
     * As colunas sao NUMERIC(12,2) e o PostgreSQL arredondaria em silencio valores com
     * mais casas; aqui eles sao recusados (mesmo criterio do cadastro de vendas).
     */
    public static void exigirPrecisaoMonetaria(BigDecimal valor) {
        if (valor != null && valor.stripTrailingZeros().scale() > 2) {
            throw new RegraNegocioException("Valores monetarios devem ter no maximo duas casas decimais: " + valor);
        }
    }
}
