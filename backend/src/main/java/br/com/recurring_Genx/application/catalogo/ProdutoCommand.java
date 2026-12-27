package br.com.recurring_Genx.application.catalogo;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.enums.ModeloCobranca;

/** Dados de um produto, na criacao e na atualizacao (substituicao completa). */
public record ProdutoCommand(
        Long categoriaId,
        Long produtoPaiId,
        String nome,
        String descricao,
        ModeloCobranca modeloCobranca,
        BigDecimal precoPadraoUnico,
        BigDecimal precoPadraoAdesao,
        BigDecimal precoPadraoMensalidade) {
}
