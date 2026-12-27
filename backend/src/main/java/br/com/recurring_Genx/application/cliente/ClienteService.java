package br.com.recurring_Genx.application.cliente;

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
import br.com.recurring_Genx.domain.entity.Cliente;
import br.com.recurring_Genx.domain.repository.ClienteRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de cliente.
 *
 * <p>O service normaliza a entrada (espacos, mascara do documento) e deixa a
 * validacao estrutural com o PostgreSQL ({@code ck_cliente_*}, {@code uk_cliente_documento}).
 * As escritas sao enviadas ao banco dentro do metodo ({@code saveAndFlush}) para que
 * as violacoes sejam traduzidas aqui, e nao no commit.
 */
@Service
@Transactional(readOnly = true)
public class ClienteService {

    private static final String RECURSO = "Cliente";
    private static final Sort ORDEM_PADRAO = Sort.by("nome").ascending().and(Sort.by("id").ascending());

    private final ClienteRepository clienteRepository;
    private final TradutorErroPostgres tradutorErro;

    public ClienteService(ClienteRepository clienteRepository, TradutorErroPostgres tradutorErro) {
        this.clienteRepository = clienteRepository;
        this.tradutorErro = tradutorErro;
    }

    @Transactional
    public ClienteResult criar(CriarClienteCommand command) {
        Objects.requireNonNull(command, "command");
        CriarClienteCommand normalizado = new CriarClienteCommand(
                command.tipoPessoa(),
                normalizarTexto(command.nome()),
                normalizarDocumento(command.documento()),
                normalizarOpcional(command.email()),
                normalizarOpcional(command.telefone()),
                normalizarOpcional(command.observacao()));
        return ClienteMapper.paraResult(salvar(ClienteMapper.paraEntidade(normalizado)));
    }

    public ClienteResult buscarPorId(Long id) {
        return ClienteMapper.paraResult(carregar(id));
    }

    public ClienteResult buscarPorDocumento(String documento) {
        String normalizado = normalizarDocumento(documento);
        if (normalizado == null) {
            throw new RecursoNaoEncontradoException(RECURSO, documento);
        }
        return clienteRepository.findByDocumento(normalizado)
                .map(ClienteMapper::paraResult)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, normalizado));
    }

    /**
     * Pesquisa por parte do nome, sem diferenciar maiusculas, ou do documento, com ou sem
     * mascara (so quando o termo tem algum digito). Termo vazio lista todos.
     * Sem ordenacao informada, ordena por nome e id.
     */
    public Page<ClienteResult> pesquisar(String busca, Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable");
        Pageable pagina = pageable.isPaged() && pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEM_PADRAO)
                : pageable;
        String termo = normalizarOpcional(busca);
        Page<Cliente> resultado;
        if (termo == null) {
            resultado = clienteRepository.findAll(pagina);
        } else if (termo.chars().anyMatch(Character::isDigit)) {
            resultado = clienteRepository.findByNomeContainingIgnoreCaseOrDocumentoContaining(termo,
                    normalizarDocumento(termo), pagina);
        } else {
            resultado = clienteRepository.findByNomeContainingIgnoreCase(termo, pagina);
        }
        return resultado.map(ClienteMapper::paraResult);
    }

    @Transactional
    public ClienteResult atualizar(AtualizarClienteCommand command) {
        Objects.requireNonNull(command, "command");
        Cliente cliente = carregar(command.id());
        ClienteMapper.aplicar(new AtualizarClienteCommand(
                command.id(),
                command.tipoPessoa(),
                normalizarTexto(command.nome()),
                normalizarDocumento(command.documento()),
                normalizarOpcional(command.email()),
                normalizarOpcional(command.telefone()),
                normalizarOpcional(command.observacao())), cliente);
        return ClienteMapper.paraResult(salvar(cliente));
    }

    /** Inativa o cliente; idempotente (mantem a data da inativacao original). */
    @Transactional
    public ClienteResult inativar(Long id) {
        Cliente cliente = carregar(id);
        cliente.inativar();
        return ClienteMapper.paraResult(salvar(cliente));
    }

    /** Reativa o cliente, limpando a data de inativacao. */
    @Transactional
    public ClienteResult ativar(Long id) {
        Cliente cliente = carregar(id);
        cliente.reativar();
        return ClienteMapper.paraResult(salvar(cliente));
    }

    private Cliente carregar(Long id) {
        Objects.requireNonNull(id, "id");
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    private Cliente salvar(Cliente cliente) {
        try {
            return clienteRepository.saveAndFlush(cliente);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }

    /** Remove espacos das pontas; obrigatoriedade e conteudo ficam com o banco. */
    private static String normalizarTexto(String valor) {
        return valor == null ? null : valor.strip();
    }

    private static String normalizarOpcional(String valor) {
        String texto = normalizarTexto(valor);
        return texto == null || texto.isEmpty() ? null : texto;
    }

    /** Remove a mascara (pontos, barras, hifens, espacos) e padroniza em maiusculas. */
    private static String normalizarDocumento(String documento) {
        if (documento == null) {
            return null;
        }
        String semMascara = documento.replaceAll("[^0-9A-Za-z]", "").toUpperCase(Locale.ROOT);
        return semMascara.isEmpty() ? null : semMascara;
    }
}
