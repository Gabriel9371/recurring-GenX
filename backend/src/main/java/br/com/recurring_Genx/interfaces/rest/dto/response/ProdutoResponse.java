package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;

import br.com.recurring_Genx.domain.enums.ModeloCobranca;


public record ProdutoResponse(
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
