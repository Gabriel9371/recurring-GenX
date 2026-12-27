package br.com.recurring_Genx.application.venda;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.comissao.ComissaoResult;
import br.com.recurring_Genx.application.comissao.ComissaoService;
import br.com.recurring_Genx.application.comissao.GerarComissaoCommand;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.domain.entity.Cliente;
import br.com.recurring_Genx.domain.entity.Negociacao;
import br.com.recurring_Genx.domain.entity.Produto;
import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.enums.StatusComissao;
import br.com.recurring_Genx.domain.repository.ClienteRepository;
import br.com.recurring_Genx.domain.repository.ComissaoRepository;
import br.com.recurring_Genx.domain.repository.NegociacaoRepository;
import br.com.recurring_Genx.domain.repository.ProdutoRepository;
import br.com.recurring_Genx.domain.repository.VendaRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de venda.
 *
 * <p>Transicoes de estado e o congelamento dos dados comerciais ficam nos metodos da
 * entidade ({@code fechar}, {@code perder}, {@code cancelar} e setters); o service so
 * converte as recusas deles em {@link RegraNegocioException}. Compatibilidade dos
 * valores com o modelo do produto, ordem das datas e transicoes continuam garantidas
 * pelo banco ({@code tg_venda_validar} e CHECKs), e as violacoes sao traduzidas.
 */
@Service
@Transactional(readOnly = true)
public class VendaService {

    private static final String RECURSO = "Venda";
    private static final Sort ORDEM_PADRAO = Sort.by(Sort.Direction.DESC, "id");

    private final VendaRepository vendaRepository;
    private final ClienteRepository clienteRepository;
    private final ProdutoRepository produtoRepository;
    private final NegociacaoRepository negociacaoRepository;
    private final ComissaoRepository comissaoRepository;
    private final ComissaoService comissaoService;
    private final TradutorErroPostgres tradutorErro;

    public VendaService(VendaRepository vendaRepository, ClienteRepository clienteRepository,
            ProdutoRepository produtoRepository, NegociacaoRepository negociacaoRepository,
            ComissaoRepository comissaoRepository, ComissaoService comissaoService,
            TradutorErroPostgres tradutorErro) {
        this.vendaRepository = vendaRepository;
        this.clienteRepository = clienteRepository;
        this.produtoRepository = produtoRepository;
        this.negociacaoRepository = negociacaoRepository;
        this.comissaoRepository = comissaoRepository;
        this.comissaoService = comissaoService;
        this.tradutorErro = tradutorErro;
    }

    @Transactional
    public VendaResult criar(CriarVendaCommand command) {
        Objects.requireNonNull(command, "command");
        exigirValoresMonetarios(command.valorUnico(), command.valorAdesao(), command.valorMensalidade());
        Cliente cliente = carregarCliente(command.clienteId());
        Produto produto = carregarProduto(command.produtoId());
        exigirAtivo(cliente);
        exigirAtivo(produto);
        Negociacao negociacao = carregarNegociacaoOpcional(command.negociacaoId());
        exigirMesmoCliente(negociacao, cliente);

        Venda venda = VendaMapper.paraEntidade(new CriarVendaCommand(command.clienteId(), command.produtoId(),
                command.negociacaoId(), command.valorUnico(), command.valorAdesao(), command.valorMensalidade(),
                normalizarOpcional(command.observacao())), cliente, produto, negociacao);
        return VendaMapper.paraResult(salvar(venda));
    }

    public VendaResult buscarPorId(Long id) {
        return VendaMapper.paraResult(carregar(id));
    }

    /** Pesquisa paginada; sem ordenacao informada, as mais recentes primeiro. */
    public Page<VendaResult> pesquisar(VendaFiltro filtro, Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable");
        VendaFiltro f = filtro != null ? filtro : VendaFiltro.semFiltros();
        Pageable pagina = pageable.isPaged() && pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEM_PADRAO)
                : pageable;
        return vendaRepository.pesquisar(f.clienteId(), f.produtoId(), f.negociacaoId(), f.status(),
                f.dataVendaDe(), f.dataVendaAte(), pagina)
                .map(VendaMapper::paraResult);
    }

    /**
     * Substitui os dados comerciais; recusado fora de EM_NEGOCIACAO (regra da entidade).
     * Cliente ou produto inativado depois do cadastro pode ser mantido, mas nao escolhido.
     */
    @Transactional
    public VendaResult atualizar(AtualizarVendaCommand command) {
        Objects.requireNonNull(command, "command");
        exigirValoresMonetarios(command.valorUnico(), command.valorAdesao(), command.valorMensalidade());
        Venda venda = carregar(command.id());
        Cliente cliente = carregarCliente(command.clienteId());
        Produto produto = carregarProduto(command.produtoId());
        if (!cliente.getId().equals(venda.getCliente().getId())) {
            exigirAtivo(cliente);
        }
        if (!produto.getId().equals(venda.getProduto().getId())) {
            exigirAtivo(produto);
        }
        Negociacao negociacao = carregarNegociacaoOpcional(command.negociacaoId());
        exigirMesmoCliente(negociacao, cliente);

        AtualizarVendaCommand normalizado = new AtualizarVendaCommand(command.id(), command.clienteId(),
                command.produtoId(), command.negociacaoId(), command.valorUnico(), command.valorAdesao(),
                command.valorMensalidade(), normalizarOpcional(command.observacao()));
        RegraNegocioException.executar(() -> VendaMapper.aplicar(normalizado, cliente, produto, negociacao, venda));
        return VendaMapper.paraResult(salvar(venda));
    }

    @Transactional
    public VendaResult atualizarObservacao(AtualizarObservacaoVendaCommand command) {
        Objects.requireNonNull(command, "command");
        Venda venda = carregar(command.id());
        venda.setObservacao(normalizarOpcional(command.observacao()));
        return VendaMapper.paraResult(salvar(venda));
    }

    /**
     * Fecha a venda e gera a comissao na mesma transacao: se a comissao nao puder ser
     * gerada (sem regra vigente, valores insuficientes, recusa do banco), a excecao
     * desfaz tambem o fechamento.
     *
     * <p>O fechamento e enviado ao banco ({@code saveAndFlush}) antes da comissao porque
     * {@code tg_comissao_validar} le o status FECHADA e a data da venda na tabela.
     */
    @Transactional
    public VendaFechadaResult fechar(FecharVendaCommand command) {
        Objects.requireNonNull(command, "command");
        Venda venda = carregar(command.id());
        RegraNegocioException.executar(() -> venda.fechar(command.dataVenda(), command.dataFechamento()));
        salvar(venda);
        ComissaoResult comissao = comissaoService.gerar(new GerarComissaoCommand(venda.getId()));
        return new VendaFechadaResult(VendaMapper.paraResult(venda), comissao);
    }

    @Transactional
    public VendaResult perder(Long id) {
        Venda venda = carregar(id);
        RegraNegocioException.executar(venda::perder);
        return VendaMapper.paraResult(salvar(venda));
    }

    /**
     * Cancela a venda. Com comissao ativa, e recusado: a comissao deve ser cancelada
     * antes ({@code ComissaoService.cancelar}). O banco garante o mesmo em
     * {@code tg_venda_validar}; aqui o erro e so antecipado com mensagem clara.
     */
    @Transactional
    public VendaResult cancelar(CancelarVendaCommand command) {
        Objects.requireNonNull(command, "command");
        Venda venda = carregar(command.id());
        if (comissaoRepository.existsByVendaIdAndStatus(venda.getId(), StatusComissao.ATIVA)) {
            throw new RegraNegocioException(
                    "Venda " + venda.getId() + " tem comissao ativa: cancele a comissao antes de cancelar a venda");
        }
        String motivo = normalizarOpcional(command.motivo());
        RegraNegocioException.executar(() -> venda.cancelar(command.dataCancelamento(), motivo));
        return VendaMapper.paraResult(salvar(venda));
    }

    /** Comissao da venda, se houver (vendas nao fechadas nao tem). */
    public Optional<ComissaoResult> buscarComissao(Long vendaId) {
        return comissaoService.buscarPorVenda(vendaId);
    }

    private Venda carregar(Long id) {
        Objects.requireNonNull(id, "id");
        return vendaRepository.findComRelacionamentosById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    private Cliente carregarCliente(Long id) {
        Objects.requireNonNull(id, "clienteId");
        return clienteRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", id));
    }

    private Produto carregarProduto(Long id) {
        Objects.requireNonNull(id, "produtoId");
        return produtoRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Produto", id));
    }

    private Negociacao carregarNegociacaoOpcional(Long id) {
        if (id == null) {
            return null;
        }
        return negociacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Negociacao", id));
    }

    private static void exigirAtivo(Cliente cliente) {
        if (!cliente.isAtivo()) {
            throw new RegraNegocioException("Cliente " + cliente.getId() + " esta inativo: reative-o para usa-lo na venda");
        }
    }

    private static void exigirAtivo(Produto produto) {
        if (!produto.isAtivo()) {
            throw new RegraNegocioException("Produto " + produto.getId() + " esta inativo e nao pode ser escolhido na venda");
        }
    }

    /** Antecipa {@code fk_venda_negociacao}: venda e negociacao do mesmo cliente. */
    private static void exigirMesmoCliente(Negociacao negociacao, Cliente cliente) {
        if (negociacao != null && !negociacao.getCliente().getId().equals(cliente.getId())) {
            throw new RegraNegocioException(
                    "A negociacao " + negociacao.getId() + " pertence a outro cliente");
        }
    }

    /**
     * As colunas sao NUMERIC(12,2) e o PostgreSQL arredondaria em silencio valores
     * com mais casas; aqui eles sao recusados.
     */
    private static void exigirValoresMonetarios(BigDecimal... valores) {
        for (BigDecimal valor : valores) {
            if (valor != null && valor.stripTrailingZeros().scale() > 2) {
                throw new RegraNegocioException("Valores monetarios devem ter no maximo duas casas decimais: " + valor);
            }
        }
    }

    private Venda salvar(Venda venda) {
        try {
            return vendaRepository.saveAndFlush(venda);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }

    private static String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.strip();
        return texto.isEmpty() ? null : texto;
    }
}
