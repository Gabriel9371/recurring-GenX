package br.com.recurring_Genx.application.comissao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/** Calculo puro (sem banco): arredondamento e divisao em parcelas. */
class CalculoComissaoTest {

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    private static BigDecimal soma(List<BigDecimal> valores) {
        return valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void divisaoExataNaoGeraResiduo() {
        assertThat(CalculoComissao.dividirEmParcelas(bd("300.00"), 3))
                .containsExactly(bd("100.00"), bd("100.00"), bd("100.00"));
    }

    @Test
    void residuoDeCentavosVaiParaAUltimaParcela() {
        assertThat(CalculoComissao.dividirEmParcelas(bd("100.00"), 3))
                .containsExactly(bd("33.33"), bd("33.33"), bd("33.34"));
        // 200/3 = 66.666...: truncado em 66.66 (nao arredondado para cima), residuo 0.02 na ultima.
        assertThat(CalculoComissao.dividirEmParcelas(bd("200.00"), 3))
                .containsExactly(bd("66.66"), bd("66.66"), bd("66.68"));
        List<BigDecimal> doze = CalculoComissao.dividirEmParcelas(bd("1000.00"), 12);
        assertThat(doze).hasSize(12);
        assertThat(doze.subList(0, 11)).allMatch(v -> v.equals(bd("83.33")));
        assertThat(doze.get(11)).isEqualTo(bd("83.37"));
        assertThat(soma(doze)).isEqualByComparingTo("1000.00");
    }

    @Test
    void parcelaUnicaRecebeOTotal() {
        assertThat(CalculoComissao.dividirEmParcelas(bd("125.50"), 1)).containsExactly(bd("125.50"));
    }

    @Test
    void menorTotalPossivelEhUmCentavoPorParcela() {
        assertThat(CalculoComissao.dividirEmParcelas(bd("0.03"), 3))
                .containsExactly(bd("0.01"), bd("0.01"), bd("0.01"));
        assertThatThrownBy(() -> CalculoComissao.dividirEmParcelas(bd("0.02"), 3))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> CalculoComissao.dividirEmParcelas(bd("0.00"), 1))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void percentualArredondaACentavosComHalfUp() {
        assertThat(CalculoComissao.valorTotal(TipoCalculoComissao.PERCENTUAL, bd("12.5000"), null, bd("1000.00")))
                .isEqualTo(bd("125.00"));
        assertThat(CalculoComissao.valorTotal(TipoCalculoComissao.PERCENTUAL, bd("10.0000"), null, bd("33.33")))
                .isEqualTo(bd("3.33"));
        assertThat(CalculoComissao.valorTotal(TipoCalculoComissao.PERCENTUAL, bd("50.0000"), null, bd("0.05")))
                .isEqualTo(bd("0.03"));
        assertThat(CalculoComissao.valorTotal(TipoCalculoComissao.PERCENTUAL, bd("7.3333"), null, bd("199.99")))
                .isEqualTo(bd("14.67"));
    }

    @Test
    void valorIntegralEValorFixo() {
        assertThat(CalculoComissao.valorTotal(TipoCalculoComissao.VALOR_INTEGRAL, null, null, bd("89.90")))
                .isEqualTo(bd("89.90"));
        assertThat(CalculoComissao.valorTotal(TipoCalculoComissao.VALOR_FIXO, null, bd("50.00"), bd("1000.00")))
                .isEqualTo(bd("50.00"));
    }

    @Test
    void parametroAusenteParaOTipoEhErroDeNegocio() {
        assertThatThrownBy(() -> CalculoComissao.valorTotal(TipoCalculoComissao.PERCENTUAL, null, null, bd("10")))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> CalculoComissao.valorTotal(TipoCalculoComissao.VALOR_FIXO, null, null, bd("10")))
                .isInstanceOf(RegraNegocioException.class);
    }
}
