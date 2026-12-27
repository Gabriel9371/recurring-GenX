package br.com.recurring_Genx.application.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Supplier;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.domain.entity.Categoria;
import br.com.recurring_Genx.domain.entity.Produto;
import br.com.recurring_Genx.domain.entity.RegraComissao;
import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.ModeloCobranca;
import br.com.recurring_Genx.domain.repository.CategoriaRepository;
import br.com.recurring_Genx.domain.repository.ComissaoRepository;
import br.com.recurring_Genx.domain.repository.ProdutoRepository;
import br.com.recurring_Genx.domain.repository.RegraComissaoRepository;
import br.com.recurring_Genx.domain.repository.VendaRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Cadastro do catalogo: categorias, produtos e regras de comissao. As consultas
 * ficam em {@link CatalogoService}.
 *
 * <p>Nada e excluido, so inativado. Quem garante a integridade e o PostgreSQL
 * (constraints e triggers das migrations V3, V4, V16, V19 e V20). As conferencias
 * daqui antecipam os triggers, que nao tem nome de constraint e por isso chegariam
 * ao usuario com uma mensagem generica.
 */
@Service
@Transactional
public class CadastroCatalogoService {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;
    private final RegraComissaoRepository regraRepository;
    private final VendaRepository vendaRepository;
    private final ComissaoRepository comissaoRepository;
    private final TradutorErroPostgres tradutorErro;

    public CadastroCatalogoService(CategoriaRepository categoriaRepository, ProdutoRepository produtoRepository,
            RegraComissaoRepository regraRepository, VendaRepository vendaRepository,
            ComissaoRepository comissaoRepository, TradutorErroPostgres tradutorErro) {
        this.categoriaRepository = categoriaRepository;
        this.produtoRepository = produtoRepository;
        this.regraRepository = regraRepository;
        this.vendaRepository = vendaRepository;
        this.comissaoRepository = comissaoRepository;
        this.tradutorErro = tradutorErro;
    }

    // ------------------------------------------------------------ categoria

    public CategoriaResult criarCategoria(CategoriaCommand command) {
        Objects.requireNonNull(command, "command");
        return salvar(new Categoria(null), command);
    }

    public CategoriaResult atualizarCategoria(Long id, CategoriaCommand command) {
        Objects.requireNonNull(command, "command");
        return salvar(carregarCategoria(id), command);
    }

    /** Ativa ou inativa; idempotente. Os produtos da categoria nao mudam. */
    public CategoriaResult definirCategoriaAtiva(Long id, boolean ativo) {
        Categoria categoria = carregarCategoria(id);
        categoria.setAtivo(ativo);
        return CatalogoMapper.paraResult(gravar(() -> categoriaRepository.saveAndFlush(categoria)));
    }

    private CategoriaResult salvar(Categoria categoria, CategoriaCommand command) {
        categoria.setNome(normalizarTexto(command.nome()));
        categoria.setDescricao(normalizarOpcional(command.descricao()));
        return CatalogoMapper.paraResult(gravar(() -> categoriaRepository.saveAndFlush(categoria)));
    }

    // -------------------------------------------------------------- produto

    public ProdutoResult criarProduto(ProdutoCommand command) {
        Objects.requireNonNull(command, "command");
        Produto produto = new Produto(null, null, command.modeloCobranca());
        return salvar(produto, command);
    }

    /**
     * Substitui os dados do produto. O modelo de cobranca nao muda se ja ha vendas ou
     * se alguma regra de comissao ficaria com base incompativel.
     */
    public ProdutoResult atualizarProduto(Long id, ProdutoCommand command) {
        Objects.requireNonNull(command, "command");
        Produto produto = carregarProduto(id);
        if (produto.getModeloCobranca() != command.modeloCobranca()) {
            exigirModeloAlteravel(id, command.modeloCobranca());
        }
        return salvar(produto, command);
    }

    /** Ativa ou inativa; idempotente. Vendas e contratos existentes nao mudam. */
    public ProdutoResult definirProdutoAtivo(Long id, boolean ativo) {
        Produto produto = carregarProduto(id);
        produto.setAtivo(ativo);
        return CatalogoMapper.paraResult(gravar(() -> produtoRepository.saveAndFlush(produto)));
    }

    private ProdutoResult salvar(Produto produto, ProdutoCommand command) {
        Categoria categoria = carregarCategoria(command.categoriaId());
        // Uma categoria inativada depois pode ser mantida, mas nao escolhida.
        if (!categoria.isAtivo() && !categoria.getId().equals(idDaCategoria(produto))) {
            throw new RegraNegocioException("Categoria " + categoria.getNome() + " esta inativa");
        }
        Produto pai = command.produtoPaiId() == null ? null : carregarProduto(command.produtoPaiId());
        exigirHierarquiaSemCiclo(produto, pai);

        produto.setCategoria(categoria);
        produto.setProdutoPai(pai);
        produto.setNome(normalizarTexto(command.nome()));
        produto.setDescricao(normalizarOpcional(command.descricao()));
        produto.setModeloCobranca(command.modeloCobranca());
        produto.setPrecoPadraoUnico(command.precoPadraoUnico());
        produto.setPrecoPadraoAdesao(command.precoPadraoAdesao());
        produto.setPrecoPadraoMensalidade(command.precoPadraoMensalidade());
        return CatalogoMapper.paraResult(gravar(() -> produtoRepository.saveAndFlush(produto)));
    }

    /** Antecipa {@code tg_produto_validar_modelo}. */
    private void exigirModeloAlteravel(Long produtoId, ModeloCobranca novo) {
        if (vendaRepository.existsByProdutoId(produtoId)) {
            throw new RegraNegocioException(
                    "O modelo de cobranca nao pode mudar: ja ha vendas deste produto. Cadastre um novo produto.");
        }
        boolean regraIncompativel = regraRepository.findByProdutoIdOrderByVigenciaInicioDescIdDesc(produtoId).stream()
                .anyMatch(regra -> !baseCompativel(novo, regra.getBaseCalculo()));
        if (regraIncompativel) {
            throw new RegraNegocioException(
                    "O modelo de cobranca nao pode mudar: ha regras de comissao com base incompativel com o novo modelo.");
        }
    }

    /** Antecipa {@code tg_produto_validar_hierarquia}, subindo do pai ate a raiz. */
    private static void exigirHierarquiaSemCiclo(Produto produto, Produto pai) {
        if (produto.getId() == null) {
            return;
        }
        for (Produto ancestral = pai; ancestral != null; ancestral = ancestral.getProdutoPai()) {
            if (produto.getId().equals(ancestral.getId())) {
                throw new RegraNegocioException("Um produto nao pode fazer parte dele mesmo nem de um produto que o contem.");
            }
        }
    }

    // ---------------------------------------------------- regra de comissao

    public RegraComissaoResult criarRegra(Long produtoId, RegraComissaoCommand command) {
        Objects.requireNonNull(command, "command");
        Produto produto = carregarProduto(produtoId);
        exigirBaseCompativel(produto, command.baseCalculo());
        RegraComissao regra = new RegraComissao(produto, normalizarTexto(command.nome()), command.baseCalculo(),
                command.tipoCalculo(), command.percentual(), command.valorFixo(), command.quantidadeParcelas(),
                command.vigenciaInicio());
        regra.setDescricao(normalizarOpcional(command.descricao()));
        regra.setVigenciaFim(command.vigenciaFim());
        regra.setRecorrente(command.recorrente());
        return CatalogoMapper.paraResult(gravar(() -> regraRepository.saveAndFlush(regra)), false);
    }

    /**
     * Substitui os dados da regra; o produto nao muda. Depois que a regra gera comissao,
     * so nome, descricao e fim da vigencia podem mudar: para um novo calculo, encerra-se
     * a vigencia e cria-se outra regra.
     */
    public RegraComissaoResult atualizarRegra(Long id, RegraComissaoCommand command) {
        Objects.requireNonNull(command, "command");
        RegraComissao regra = carregarRegra(id);
        boolean usada = comissaoRepository.existsByRegraComissaoId(id);
        if (usada) {
            exigirCalculoInalterado(regra, command);
            exigirFimDepoisDaUltimaVenda(regra, command.vigenciaFim());
        } else {
            exigirBaseCompativel(regra.getProduto(), command.baseCalculo());
        }
        regra.setNome(normalizarTexto(command.nome()));
        regra.setDescricao(normalizarOpcional(command.descricao()));
        regra.setBaseCalculo(command.baseCalculo());
        regra.definirCalculo(command.tipoCalculo(), command.percentual(), command.valorFixo());
        regra.setQuantidadeParcelas(command.quantidadeParcelas());
        regra.setVigenciaInicio(command.vigenciaInicio());
        regra.setVigenciaFim(command.vigenciaFim());
        regra.setRecorrente(command.recorrente());
        return CatalogoMapper.paraResult(gravar(() -> regraRepository.saveAndFlush(regra)), usada);
    }

    /** Ativa ou inativa; idempotente. Reativar e recusado se outra regra ativa cobre o periodo. */
    public RegraComissaoResult definirRegraAtiva(Long id, boolean ativo) {
        RegraComissao regra = carregarRegra(id);
        regra.setAtivo(ativo);
        return CatalogoMapper.paraResult(gravar(() -> regraRepository.saveAndFlush(regra)),
                comissaoRepository.existsByRegraComissaoId(id));
    }

    /** Antecipa {@code tg_regra_comissao_validar} (parametros congelados). */
    private static void exigirCalculoInalterado(RegraComissao regra, RegraComissaoCommand command) {
        boolean igual = regra.getBaseCalculo() == command.baseCalculo()
                && regra.getTipoCalculo() == command.tipoCalculo()
                && mesmoValor(regra.getPercentual(), command.percentual())
                && mesmoValor(regra.getValorFixo(), command.valorFixo())
                && regra.getQuantidadeParcelas() == command.quantidadeParcelas()
                && regra.isRecorrente() == command.recorrente()
                && regra.getVigenciaInicio().equals(command.vigenciaInicio());
        if (!igual) {
            throw new RegraNegocioException("Esta regra ja gerou comissao: so nome, descricao e fim da vigencia podem "
                    + "mudar. Para um novo calculo, encerre a vigencia e crie outra regra.");
        }
    }

    /** Antecipa {@code tg_regra_comissao_validar} (vigencia cobre as vendas ja comissionadas). */
    private void exigirFimDepoisDaUltimaVenda(RegraComissao regra, LocalDate fim) {
        if (fim == null || fim.equals(regra.getVigenciaFim())) {
            return;
        }
        comissaoRepository.findUltimaDataVendaPorRegra(regra.getId()).filter(fim::isBefore).ifPresent(ultima -> {
            throw new RegraNegocioException("A vigencia nao pode terminar antes de "
                    + "%02d/%02d/%d".formatted(ultima.getDayOfMonth(), ultima.getMonthValue(), ultima.getYear())
                    + ", data da ultima venda que usou esta regra.");
        });
    }

    private static void exigirBaseCompativel(Produto produto, BaseCalculoComissao base) {
        if (!baseCompativel(produto.getModeloCobranca(), base)) {
            throw new RegraNegocioException("A base de calculo escolhida nao existe no modelo de cobranca deste produto.");
        }
    }

    /** Espelha {@code fn_base_calculo_compativel} (V14). */
    private static boolean baseCompativel(ModeloCobranca modelo, BaseCalculoComissao base) {
        return switch (modelo) {
            case UNICA -> base == BaseCalculoComissao.VALOR_UNICO;
            case RECORRENTE -> base == BaseCalculoComissao.MENSALIDADE;
            case INICIAL_RECORRENTE -> base == BaseCalculoComissao.ADESAO || base == BaseCalculoComissao.MENSALIDADE;
        };
    }

    // ---------------------------------------------------------------- apoio

    private Categoria carregarCategoria(Long id) {
        Objects.requireNonNull(id, "id");
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria", id));
    }

    private Produto carregarProduto(Long id) {
        Objects.requireNonNull(id, "id");
        return produtoRepository.findComRelacionamentosById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto", id));
    }

    private RegraComissao carregarRegra(Long id) {
        Objects.requireNonNull(id, "id");
        return regraRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Regra de comissao", id));
    }

    private <T> T gravar(Supplier<T> escrita) {
        try {
            return escrita.get();
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }

    private static Long idDaCategoria(Produto produto) {
        return produto.getCategoria() == null ? null : produto.getCategoria().getId();
    }

    /** Compara sem considerar a escala: 10 e 10.0000 sao iguais. */
    private static boolean mesmoValor(BigDecimal a, BigDecimal b) {
        return a == null || b == null ? a == b : a.compareTo(b) == 0;
    }

    /** Remove espacos das pontas; obrigatoriedade e conteudo ficam com o banco. */
    private static String normalizarTexto(String valor) {
        return valor == null ? null : valor.strip();
    }

    private static String normalizarOpcional(String valor) {
        String texto = normalizarTexto(valor);
        return texto == null || texto.isEmpty() ? null : texto;
    }
}
