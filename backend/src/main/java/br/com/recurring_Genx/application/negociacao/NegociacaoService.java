package br.com.recurring_Genx.application.negociacao;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.venda.VendaMapper;
import br.com.recurring_Genx.application.venda.VendaResult;
import br.com.recurring_Genx.domain.entity.Cliente;
import br.com.recurring_Genx.domain.entity.Negociacao;
import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.repository.ClienteRepository;
import br.com.recurring_Genx.domain.repository.NegociacaoRepository;
import br.com.recurring_Genx.domain.repository.VendaRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de negociacao: agrupa vendas de uma mesma ocasiao para um cliente.
 * A negociacao e opcional para a venda; vincular so e possivel enquanto a venda esta
 * em EM_NEGOCIACAO (regra da entidade) e para vendas do mesmo cliente
 * ({@code fk_venda_negociacao}, antecipada aqui).
 */
@Service
@Transactional(readOnly = true)
public class NegociacaoService {

    private static final String RECURSO = "Negociacao";
    private static final Sort ORDEM_PADRAO = Sort.by(Sort.Direction.DESC, "dataInicio")
            .and(Sort.by(Sort.Direction.DESC, "id"));

    private final NegociacaoRepository negociacaoRepository;
    private final ClienteRepository clienteRepository;
    private final VendaRepository vendaRepository;
    private final TradutorErroPostgres tradutorErro;

    public NegociacaoService(NegociacaoRepository negociacaoRepository, ClienteRepository clienteRepository,
            VendaRepository vendaRepository, TradutorErroPostgres tradutorErro) {
        this.negociacaoRepository = negociacaoRepository;
        this.clienteRepository = clienteRepository;
        this.vendaRepository = vendaRepository;
        this.tradutorErro = tradutorErro;
    }

    @Transactional
    public NegociacaoResult criar(CriarNegociacaoCommand command) {
        Objects.requireNonNull(command, "command");
        Long clienteId = Objects.requireNonNull(command.clienteId(), "clienteId");
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", clienteId));
        Negociacao negociacao = NegociacaoMapper.paraEntidade(new CriarNegociacaoCommand(clienteId,
                normalizarTexto(command.titulo()), normalizarOpcional(command.descricao()), command.dataInicio()),
                cliente);
        return NegociacaoMapper.paraResult(salvar(negociacao));
    }

    public NegociacaoResult buscarPorId(Long id) {
        return NegociacaoMapper.paraResult(carregar(id));
    }

    /** Pesquisa paginada; sem ordenacao informada, as mais recentes (data de inicio) primeiro. */
    public Page<NegociacaoResult> pesquisar(NegociacaoFiltro filtro, Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable");
        Long clienteId = filtro != null ? filtro.clienteId() : null;
        String titulo = filtro != null ? normalizarOpcional(filtro.titulo()) : null;
        Pageable pagina = pageable.isPaged() && pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEM_PADRAO)
                : pageable;
        return negociacaoRepository.pesquisar(clienteId, padraoLike(titulo), pagina)
                .map(NegociacaoMapper::paraResult);
    }

    @Transactional
    public NegociacaoResult atualizar(AtualizarNegociacaoCommand command) {
        Objects.requireNonNull(command, "command");
        Negociacao negociacao = carregar(command.id());
        NegociacaoMapper.aplicar(new AtualizarNegociacaoCommand(command.id(), normalizarTexto(command.titulo()),
                normalizarOpcional(command.descricao()), command.dataInicio()), negociacao);
        return NegociacaoMapper.paraResult(salvar(negociacao));
    }

    /** Vincula uma venda existente, do mesmo cliente e ainda em EM_NEGOCIACAO. */
    @Transactional
    public VendaResult vincularVenda(VincularVendaCommand command) {
        Objects.requireNonNull(command, "command");
        Negociacao negociacao = carregar(command.negociacaoId());
        Long vendaId = Objects.requireNonNull(command.vendaId(), "vendaId");
        Venda venda = vendaRepository.findComRelacionamentosById(vendaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Venda", vendaId));
        if (!venda.getCliente().getId().equals(negociacao.getCliente().getId())) {
            throw new RegraNegocioException("A venda " + vendaId + " pertence a outro cliente da negociacao "
                    + negociacao.getId());
        }
        RegraNegocioException.executar(() -> venda.setNegociacao(negociacao));
        try {
            vendaRepository.saveAndFlush(venda);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
        return VendaMapper.paraResult(venda);
    }

    /** Vendas vinculadas a negociacao, por ordem de cadastro. */
    public List<VendaResult> listarVendas(Long negociacaoId) {
        Objects.requireNonNull(negociacaoId, "negociacaoId");
        if (!negociacaoRepository.existsById(negociacaoId)) {
            throw new RecursoNaoEncontradoException(RECURSO, negociacaoId);
        }
        return vendaRepository.findByNegociacaoComRelacionamentos(negociacaoId).stream()
                .map(VendaMapper::paraResult)
                .toList();
    }

    private Negociacao carregar(Long id) {
        Objects.requireNonNull(id, "id");
        return negociacaoRepository.findComClienteById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    private Negociacao salvar(Negociacao negociacao) {
        try {
            return negociacaoRepository.saveAndFlush(negociacao);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }

    /** '%termo%' em minusculas, com os curingas do usuario escapados por '!'. */
    private static String padraoLike(String termo) {
        if (termo == null) {
            return null;
        }
        String escapado = termo.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escapado + "%";
    }

    private static String normalizarTexto(String valor) {
        return valor == null ? null : valor.strip();
    }

    private static String normalizarOpcional(String valor) {
        String texto = normalizarTexto(valor);
        return texto == null || texto.isEmpty() ? null : texto;
    }
}
