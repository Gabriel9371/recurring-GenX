package br.com.recurring_Genx.application.catalogo;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.domain.repository.CategoriaRepository;
import br.com.recurring_Genx.domain.repository.ComissaoRepository;
import br.com.recurring_Genx.domain.repository.ProdutoRepository;
import br.com.recurring_Genx.domain.repository.RegraComissaoRepository;

/**
 * Consultas do catalogo (categorias, produtos e regras de comissao). As escritas
 * ficam em {@link CadastroCatalogoService}.
 * Devolve apenas Results, montados dentro da transacao.
 */
@Service
@Transactional(readOnly = true)
public class CatalogoService {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;
    private final RegraComissaoRepository regraComissaoRepository;
    private final ComissaoRepository comissaoRepository;

    public CatalogoService(CategoriaRepository categoriaRepository, ProdutoRepository produtoRepository,
            RegraComissaoRepository regraComissaoRepository, ComissaoRepository comissaoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.produtoRepository = produtoRepository;
        this.regraComissaoRepository = regraComissaoRepository;
        this.comissaoRepository = comissaoRepository;
    }

    /** Categorias ativas, por nome. */
    public List<CategoriaResult> listarCategoriasAtivas() {
        return categoriaRepository.findByAtivoTrueOrderByNomeAsc().stream()
                .map(CatalogoMapper::paraResult)
                .toList();
    }

    /** Todas as categorias, inclusive inativas, por nome. */
    public List<CategoriaResult> listarCategorias() {
        return categoriaRepository.findAllByOrderByNomeAsc().stream()
                .map(CatalogoMapper::paraResult)
                .toList();
    }

    /** Produtos ativos, por nome, com categoria e produto pai resolvidos. */
    public List<ProdutoResult> listarProdutosAtivos() {
        return produtoRepository.findAtivosComRelacionamentos().stream()
                .map(CatalogoMapper::paraResult)
                .toList();
    }

    /** Todos os produtos, inclusive inativos, por nome. */
    public List<ProdutoResult> listarProdutos() {
        return produtoRepository.findTodosComRelacionamentos().stream()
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
     * Regra de comissao do fechamento (nao recorrente) ativa do produto, vigente na data. Vazio quando nenhuma
     * regra cobre a data; o banco garante que nunca ha mais de uma.
     *
     * @throws RecursoNaoEncontradoException se o produto nao existe
     */
    public Optional<RegraComissaoResult> buscarRegraVigente(Long produtoId, LocalDate data) {
        Objects.requireNonNull(produtoId, "produtoId");
        Objects.requireNonNull(data, "data");
        exigirProduto(produtoId);
        return regraComissaoRepository.findVigente(produtoId, data, false)
                .map(regra -> CatalogoMapper.paraResult(regra,
                        comissaoRepository.existsByRegraComissaoId(regra.getId())));
    }

    /**
     * Todas as regras do produto (ativas ou nao), da vigencia mais recente para a mais antiga.
     *
     * @throws RecursoNaoEncontradoException se o produto nao existe
     */
    public List<RegraComissaoResult> listarRegras(Long produtoId) {
        Objects.requireNonNull(produtoId, "produtoId");
        exigirProduto(produtoId);
        Set<Long> usadas = comissaoRepository.findRegrasUsadasDoProduto(produtoId);
        return regraComissaoRepository.findByProdutoIdOrderByVigenciaInicioDescIdDesc(produtoId).stream()
                .map(regra -> CatalogoMapper.paraResult(regra, usadas.contains(regra.getId())))
                .toList();
    }

    private void exigirProduto(Long produtoId) {
        if (!produtoRepository.existsById(produtoId)) {
            throw new RecursoNaoEncontradoException("Produto", produtoId);
        }
    }
}
