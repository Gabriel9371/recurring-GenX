package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/** Copia da regra usada no calculo, congelada na comissao. */
public record RegraAplicadaResponse(
        Long regraComissaoId,
        String nome,
        BaseCalculoComissao baseCalculo,
        TipoCalculoComissao tipoCalculo,
        BigDecimal percentual,
        BigDecimal valorFixo,
        int quantidadeParcelas) {
}
