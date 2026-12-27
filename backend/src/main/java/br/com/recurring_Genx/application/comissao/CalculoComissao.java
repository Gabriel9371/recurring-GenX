package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/**
 * Calculo da comissao e das parcelas, so com {@link BigDecimal} e arredondamento explicito.
 *
 * <ul>
 * <li>Valor base: o valor da venda indicado pela base de calculo da regra.</li>
 * <li>Total: VALOR_INTEGRAL = base; PERCENTUAL = base x percentual / 100, arredondado
 * a centavos com {@link RoundingMode#HALF_UP}; VALOR_FIXO = valor fixo da regra.</li>
 * <li>Parcelas: total / quantidade truncado em centavos; o residuo vai para a ultima.</li>
 * </ul>
 */
final class CalculoComissao {

    static final int CASAS_MOEDA = 2;
    static final RoundingMode ARREDONDAMENTO_MOEDA = RoundingMode.HALF_UP;

    private static final BigDecimal CEM = BigDecimal.valueOf(100);
    private static final BigDecimal CENTAVO = new BigDecimal("0.01");

    private CalculoComissao() {
    }

    static BigDecimal valorBase(BaseCalculoComissao base, Venda venda) {
        BigDecimal valor = switch (base) {
            case VALOR_UNICO -> venda.getValorUnico();
            case ADESAO -> venda.getValorAdesao();
            case MENSALIDADE -> venda.getValorMensalidade();
        };
        if (valor == null) {
            throw new RegraNegocioException("Venda " + venda.getId() + " nao tem o valor usado como base da comissao ("
                    + base + ")");
        }
        return valor.setScale(CASAS_MOEDA, ARREDONDAMENTO_MOEDA);
    }

    static BigDecimal valorTotal(TipoCalculoComissao tipo, BigDecimal percentual, BigDecimal valorFixo,
            BigDecimal valorBase) {
        return switch (tipo) {
            case VALOR_INTEGRAL -> valorBase;
            case PERCENTUAL -> valorBase.multiply(exigirParametro(percentual, "percentual"))
                    .divide(CEM, CASAS_MOEDA, ARREDONDAMENTO_MOEDA);
            case VALOR_FIXO -> exigirParametro(valorFixo, "valor fixo").setScale(CASAS_MOEDA, ARREDONDAMENTO_MOEDA);
        };
    }

    /**
     * Divide o total em {@code quantidade} parcelas de pelo menos um centavo. As
     * primeiras recebem o quociente truncado; a ultima, o quociente mais o residuo.
     */
    static List<BigDecimal> dividirEmParcelas(BigDecimal total, int quantidade) {
        if (quantidade < 1) {
            throw new IllegalArgumentException("Quantidade de parcelas deve ser maior ou igual a 1");
        }
        BigDecimal minimo = CENTAVO.multiply(BigDecimal.valueOf(quantidade));
        if (total.compareTo(minimo) < 0) {
            throw new RegraNegocioException("Valor da comissao (" + total + ") nao comporta " + quantidade
                    + " parcela(s) de pelo menos 0.01");
        }
        BigDecimal parcela = total.divide(BigDecimal.valueOf(quantidade), CASAS_MOEDA, RoundingMode.DOWN);
        BigDecimal ultima = total.subtract(parcela.multiply(BigDecimal.valueOf(quantidade - 1L)));

        List<BigDecimal> parcelas = new ArrayList<>(quantidade);
        for (int i = 1; i < quantidade; i++) {
            parcelas.add(parcela);
        }
        parcelas.add(ultima);
        return List.copyOf(parcelas);
    }

    private static BigDecimal exigirParametro(BigDecimal valor, String nome) {
        if (valor == null) {
            throw new RegraNegocioException("Regra de comissao sem " + nome + " para o tipo de calculo");
        }
        return valor;
    }
}
