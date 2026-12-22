package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/**
 * Snapshot da regra gravado na comissao. Reflete a regra no momento do calculo,
 * nao o estado atual da regra.
 */
public record RegraAplicadaResult(
        Long regraComissaoId,
        String nome,
        BaseCalculoComissao baseCalculo,
        TipoCalculoComissao tipoCalculo,
        BigDecimal percentual,
        BigDecimal valorFixo,
        int quantidadeParcelas) {
}
