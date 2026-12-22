package br.com.recurring_Genx.application.catalogo;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.enums.ModeloCobranca;

/** Produto com os dados de categoria e produto pai ja resolvidos (sem proxies LAZY). */
public record ProdutoResult(
        Long id,
        Long categoriaId,
        String categoriaNome,
        Long produtoPaiId,
        String produtoPaiNome,
        String nome,
        String descricao,
        ModeloCobranca modeloCobranca,
        BigDecimal precoPadraoUnico,
        BigDecimal precoPadraoAdesao,
        BigDecimal precoPadraoMensalidade,
        boolean ativo) {
}
