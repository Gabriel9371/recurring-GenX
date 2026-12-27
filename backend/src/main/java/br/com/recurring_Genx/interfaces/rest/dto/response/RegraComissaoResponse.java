package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/** {@code usada}: ja gerou comissao, entao o calculo esta congelado. */
public record RegraComissaoResponse(
        Long id,
        Long produtoId,
        String nome,
        String descricao,
        BaseCalculoComissao baseCalculo,
        TipoCalculoComissao tipoCalculo,
        BigDecimal percentual,
        BigDecimal valorFixo,
        int quantidadeParcelas,
        LocalDate vigenciaInicio,
        LocalDate vigenciaFim,
        boolean recorrente,
        boolean ativo,
        boolean usada) {
}
