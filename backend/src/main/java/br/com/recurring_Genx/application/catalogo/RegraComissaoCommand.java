package br.com.recurring_Genx.application.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/** Dados de uma regra de comissao, na criacao e na atualizacao (substituicao completa). */
public record RegraComissaoCommand(
        String nome,
        String descricao,
        BaseCalculoComissao baseCalculo,
        TipoCalculoComissao tipoCalculo,
        BigDecimal percentual,
        BigDecimal valorFixo,
        int quantidadeParcelas,
        LocalDate vigenciaInicio,
        LocalDate vigenciaFim,
        boolean recorrente) {
}
