package br.com.recurring_Genx.application.catalogo;

import br.com.recurring_Genx.domain.entity.Categoria;
import br.com.recurring_Genx.domain.entity.Produto;
import br.com.recurring_Genx.domain.entity.RegraComissao;

/**
 * Conversao explicita das entidades do catalogo em Results. Deve ser chamada
 * dentro da transacao: le categoria e produto pai, carregados por JOIN FETCH.
 */
final class CatalogoMapper {

    private CatalogoMapper() {
    }

    static CategoriaResult paraResult(Categoria categoria) {
        return new CategoriaResult(
                categoria.getId(),
                categoria.getNome(),
                categoria.getDescricao(),
                categoria.isAtivo());
    }

    static ProdutoResult paraResult(Produto produto) {
        Categoria categoria = produto.getCategoria();
        Produto pai = produto.getProdutoPai();
        return new ProdutoResult(
                produto.getId(),
                categoria.getId(),
                categoria.getNome(),
                pai != null ? pai.getId() : null,
                pai != null ? pai.getNome() : null,
                produto.getNome(),
                produto.getDescricao(),
                produto.getModeloCobranca(),
                produto.getPrecoPadraoUnico(),
                produto.getPrecoPadraoAdesao(),
                produto.getPrecoPadraoMensalidade(),
                produto.isAtivo());
    }

    /** Usa apenas o id do produto, que o proxy LAZY fornece sem consultar o banco. */
    static RegraComissaoResult paraResult(RegraComissao regra, boolean usada) {
        return new RegraComissaoResult(
                regra.getId(),
                regra.getProduto() != null ? regra.getProduto().getId() : null,
                regra.getNome(),
                regra.getDescricao(),
                regra.getBaseCalculo(),
                regra.getTipoCalculo(),
                regra.getPercentual(),
                regra.getValorFixo(),
                regra.getQuantidadeParcelas(),
                regra.getVigenciaInicio(),
                regra.getVigenciaFim(),
                regra.isRecorrente(),
                regra.isAtivo(),
                usada);
    }
}
