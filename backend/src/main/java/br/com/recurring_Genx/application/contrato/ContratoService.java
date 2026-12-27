package br.com.recurring_Genx.application.contrato;

import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.comissao.ComissaoMensalService;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.recebimento.CalculoFinanceiro;
import br.com.recurring_Genx.domain.entity.Contrato;
import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.enums.ModeloCobranca;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.domain.enums.StatusVenda;
import br.com.recurring_Genx.domain.repository.ContratoRepository;
import br.com.recurring_Genx.domain.repository.VendaRepository;
import br.com.recurring_Genx.infrastructure.persistence.ContextoHistoricoContrato;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de contrato.
 *
 * <p>O modelo nao define transicoes de status do contrato (a entidade expoe
 * {@code setStatus}, e o banco nao restringe a sequencia): o service nao impoe
 * nenhuma. Valem so as regras do banco: contrato nao cancelado exige venda FECHADA
 * ({@code tg_contrato_validar}) e ATIVO/SUSPENSO exigem dia de vencimento
 * ({@code ck_contrato_dia_vencimento_obrigatorio}).
 *
 * <p>Toda escrita trava o contrato ({@code SELECT ... FOR UPDATE}) e passa por
 * {@link ContextoHistoricoContrato}, que define o motivo do historico gerado pelo
 * banco e o limpa em seguida. As comissoes mensais acompanham a alteracao na mesma
 * transacao ({@link ComissaoMensalService}).
 */
@Service
@Transactional(readOnly = true)
public class ContratoService {

    private static final String RECURSO = "Contrato";
    private static final Sort ORDEM_PADRAO = Sort.by(Sort.Direction.DESC, "id");
    private static final Sort ORDEM_POR_FIM = Sort.by("dataFim", "id");

    private final ContratoRepository contratoRepository;
    private final VendaRepository vendaRepository;
    private final ContextoHistoricoContrato contextoHistorico;
    private final ComissaoMensalService comissaoMensalService;
    private final TradutorErroPostgres tradutorErro;

    public ContratoService(ContratoRepository contratoRepository, VendaRepository vendaRepository,
            ContextoHistoricoContrato contextoHistorico, ComissaoMensalService comissaoMensalService,
            TradutorErroPostgres tradutorErro) {
        this.contratoRepository = contratoRepository;
        this.vendaRepository = vendaRepository;
        this.contextoHistorico = contextoHistorico;
        this.comissaoMensalService = comissaoMensalService;
        this.tradutorErro = tradutorErro;
    }

    /**
     * Cria o contrato PENDENTE. Antecipa as recusas do banco (venda FECHADA, produto
     * recorrente, um contrato por venda), que continua sendo a garantia final.
     */
    @Transactional
    public ContratoResult criar(CriarContratoCommand command) {
        Objects.requireNonNull(command, "command");
        Long vendaId = Objects.requireNonNull(command.vendaId(), "vendaId");
        CalculoFinanceiro.exigirPrecisaoMonetaria(command.valorMensalidade());
        Short diaVencimento = paraDiaVencimento(command.diaVencimento());

        Venda venda = vendaRepository.findComRelacionamentosById(vendaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Venda", vendaId));
        if (venda.getStatus() != StatusVenda.FECHADA) {
            throw new RegraNegocioException("Contrato exige venda FECHADA (venda " + vendaId + " está "
                    + venda.getStatus() + ")");
        }
        if (venda.getProduto().getModeloCobranca() == ModeloCobranca.UNICA) {
            throw new RegraNegocioException("Contrato exige produto recorrente (venda " + vendaId
                    + " é de produto com cobrança UNICA)");
        }
        if (contratoRepository.existsByVendaId(vendaId)) {
            throw new RegraNegocioException("Venda " + vendaId + " já possui contrato");
        }

        Contrato contrato = ContratoMapper.paraEntidade(new CriarContratoCommand(vendaId, command.dataInicio(),
                command.dataFim(), command.valorMensalidade(), command.diaVencimento(),
                normalizarOpcional(command.observacao()), null), diaVencimento, venda);
        executarComHistorico(command.motivo(), () -> contratoRepository.save(contrato));
        return ContratoMapper.paraResult(contrato);
    }

    public ContratoResult buscarPorId(Long id) {
        Objects.requireNonNull(id, "id");
        return contratoRepository.findComRelacionamentosById(id)
                .map(ContratoMapper::paraResult)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    /** Contrato da venda, se houver (cada venda tem no maximo um: {@code uk_contrato_venda}). */
    public Optional<ContratoResult> buscarPorVenda(Long vendaId) {
        Objects.requireNonNull(vendaId, "vendaId");
        if (!vendaRepository.existsById(vendaId)) {
            throw new RecursoNaoEncontradoException("Venda", vendaId);
        }
        return contratoRepository.findByVendaComRelacionamentos(vendaId).map(ContratoMapper::paraResult);
    }

    /**
     * Pesquisa paginada. Sem ordenacao informada, os mais recentes primeiro ou, no filtro por
     * fim da vigencia, os que terminam antes primeiro.
     */
    public Page<ContratoResult> pesquisar(ContratoFiltro filtro, Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable");
        ContratoFiltro f = filtro != null ? filtro : new ContratoFiltro(null, null, null);
        Sort ordem = f.dataFimAte() != null ? ORDEM_POR_FIM : ORDEM_PADRAO;
        Pageable pagina = pageable.isPaged() && pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ordem)
                : pageable;
        return contratoRepository.pesquisar(f.clienteId(), f.status(), f.dataFimAte(), pagina)
                .map(ContratoMapper::paraResult);
    }

    /** Substitui os campos mutaveis (datas, mensalidade, dia de vencimento, observacao). */
    @Transactional
    public ContratoResult atualizar(AtualizarContratoCommand command) {
        Objects.requireNonNull(command, "command");
        CalculoFinanceiro.exigirPrecisaoMonetaria(command.valorMensalidade());
        Short diaVencimento = paraDiaVencimento(command.diaVencimento());
        Contrato contrato = travar(command.id());

        AtualizarContratoCommand normalizado = new AtualizarContratoCommand(command.id(), command.dataInicio(),
                command.dataFim(), command.valorMensalidade(), command.diaVencimento(),
                normalizarOpcional(command.observacao()), null);
        comissaoMensalService.antesDeAlterar(contrato);
        executarComHistorico(command.motivo(), () -> ContratoMapper.aplicar(normalizado, diaVencimento, contrato));
        comissaoMensalService.depoisDeAlterar(contrato);
        return ContratoMapper.paraResult(contrato);
    }

    /**
     * Altera o status. Sem transicoes impostas pelo Java (o modelo nao as define); a
     * exigencia de venda FECHADA para status nao cancelado e antecipada aqui.
     */
    @Transactional
    public ContratoResult alterarStatus(AlterarStatusContratoCommand command) {
        Objects.requireNonNull(command, "command");
        StatusContrato novoStatus = Objects.requireNonNull(command.status(), "status");
        Contrato contrato = travar(command.id());
        StatusVenda statusVenda = contrato.getVenda().getStatus();
        if (novoStatus != StatusContrato.CANCELADO && statusVenda != StatusVenda.FECHADA) {
            throw new RegraNegocioException("Contrato " + contrato.getId() + " só pode ficar " + novoStatus
                    + " com a venda FECHADA (venda está " + statusVenda + ")");
        }
        comissaoMensalService.antesDeAlterar(contrato);
        executarComHistorico(command.motivo(), () -> contrato.setStatus(novoStatus));
        comissaoMensalService.depoisDeAlterar(contrato);
        return ContratoMapper.paraResult(contrato);
    }

    private Contrato travar(Long id) {
        Objects.requireNonNull(id, "id");
        return contratoRepository.findByIdParaAtualizacao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    private void executarComHistorico(String motivo, Runnable alteracoes) {
        try {
            contextoHistorico.executar(normalizarOpcional(motivo), null, alteracoes);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }

    /**
     * A coluna e SMALLINT; valores fora dessa faixa sao recusados aqui para nao serem
     * truncados na conversao. A faixa 1..31 e conferida pelo banco.
     */
    static Short paraDiaVencimento(Integer dia) {
        if (dia == null) {
            return null;
        }
        if (dia < Short.MIN_VALUE || dia > Short.MAX_VALUE) {
            throw new RegraNegocioException("Dia de vencimento inválido: " + dia);
        }
        return dia.shortValue();
    }

    private static String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.strip();
        return texto.isEmpty() ? null : texto;
    }
}
