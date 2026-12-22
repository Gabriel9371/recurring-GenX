package br.com.recurring_Genx.application.catalogo;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.domain.repository.CategoriaRepository;
import br.com.recurring_Genx.domain.repository.ProdutoRepository;
import br.com.recurring_Genx.domain.repository.RegraComissaoRepository;

/**
 * Consultas do catalogo (categorias, produtos e regras de comissao).
 * Devolve apenas Results, montados dentro da transacao.
 */
@Service
@Transactional(readOnly = true)
public class CatalogoService {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;
    private final RegraComissaoRepository regraComissaoRepository;

    public CatalogoService(CategoriaRepository categoriaRepository, ProdutoRepository produtoRepository,
            RegraComissaoRepository regraComissaoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.produtoRepository = produtoRepository;
        this.regraComissaoRepository = regraComissaoRepository;
    }

    /** Categorias ativas, por nome. */
    public List<CategoriaResult> listarCategoriasAtivas() {
        return categoriaRepository.findByAtivoTrueOrderByNomeAsc().stream()
                .map(CatalogoMapper::paraResult)
                .toList();
    }

    /** Produtos ativos, por nome, com categoria e produto pai resolvidos. */
    public List<ProdutoResult> listarProdutosAtivos() {
        return produtoRepository.findAtivosComRelacionamentos().stream()
                .map(CatalogoMapper::paraResult)
                .toList();
    }

    public ProdutoResult buscarProduto(Long id) {
        Objects.requireNonNull(id, "id");
        return produtoRepository.findComRelacionamentosById(id)
                .map(CatalogoMapper::paraResult)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto", id));
    }

    /**
     * Regra de comissao ativa do produto vigente na data. Vazio quando nenhuma
     * regra cobre a data; o banco garante que nunca ha mais de uma.
     *
     * @throws RecursoNaoEncontradoException se o produto nao existe
     */
    public Optional<RegraComissaoResult> buscarRegraVigente(Long produtoId, LocalDate data) {
        Objects.requireNonNull(produtoId, "produtoId");
        Objects.requireNonNull(data, "data");
        if (!produtoRepository.existsById(produtoId)) {
            throw new RecursoNaoEncontradoException("Produto", produtoId);
        }
        return regraComissaoRepository.findVigente(produtoId, data)
                .map(CatalogoMapper::paraResult);
    }
}
