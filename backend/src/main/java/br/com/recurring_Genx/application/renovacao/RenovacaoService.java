package br.com.recurring_Genx.application.renovacao;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.comissao.ComissaoMensalService;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.recebimento.CalculoFinanceiro;
import br.com.recurring_Genx.domain.entity.Contrato;
import br.com.recurring_Genx.domain.entity.Renovacao;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.domain.repository.ContratoRepository;
import br.com.recurring_Genx.domain.repository.RenovacaoRepository;
import br.com.recurring_Genx.infrastructure.persistence.ContextoHistoricoContrato;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de renovacao. Renovacoes sao append-only (sem edicao ou exclusao).
 *
 * <p>Registro atomico, numa transacao: (1) trava o contrato com
 * {@code SELECT ... FOR UPDATE}, serializando renovacoes do mesmo contrato;
 * (2) numero = maior numero + 1, lido depois do lock; (3) insere a renovacao;
 * (4) atualiza o contrato com {@code app.renovacao_id} definido, para que o historico
 * gerado pelo banco aponte para ela (FK composta garante o mesmo contrato). Qualquer
 * falha desfaz tudo.
 *
 * <p>Efeito no contrato (o modelo nao define outro): o fim do periodo renovado passa
 * a ser o fim do contrato e, se informada, a nova mensalidade passa a ser a do
 * contrato. Status e data de inicio nao mudam. Contrato CANCELADO nao e renovado.
 */
@Service
@Transactional(readOnly = true)
public class RenovacaoService {

    private static final String RECURSO = "Renovação";

    private final RenovacaoRepository renovacaoRepository;
    private final ContratoRepository contratoRepository;
    private final ContextoHistoricoContrato contextoHistorico;
    private final ComissaoMensalService comissaoMensalService;
    private final TradutorErroPostgres tradutorErro;

    public RenovacaoService(RenovacaoRepository renovacaoRepository, ContratoRepository contratoRepository,
            ContextoHistoricoContrato contextoHistorico, ComissaoMensalService comissaoMensalService,
            TradutorErroPostgres tradutorErro) {
        this.renovacaoRepository = renovacaoRepository;
        this.contratoRepository = contratoRepository;
        this.contextoHistorico = contextoHistorico;
        this.comissaoMensalService = comissaoMensalService;
        this.tradutorErro = tradutorErro;
    }

    @Transactional
    public RenovacaoResult registrar(RegistrarRenovacaoCommand command) {
        Objects.requireNonNull(command, "command");
        Long contratoId = Objects.requireNonNull(command.contratoId(), "contratoId");
        BigDecimal novaMensalidade = command.valorMensalidadeNovo();
        CalculoFinanceiro.exigirPrecisaoMonetaria(novaMensalidade);

        // 1. Lock antes de ler o ultimo numero.
        Contrato contrato = contratoRepository.findByIdParaAtualizacao(contratoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato", contratoId));
        if (contrato.getStatus() == StatusContrato.CANCELADO) {
            throw new RegraNegocioException("Contrato " + contratoId + " cancelado: não pode ser renovado");
        }
        comissaoMensalService.antesDeAlterar(contrato);
        int numero = renovacaoRepository.findUltimoNumero(contratoId) + 1;

        String observacao = command.observacao() == null || command.observacao().isBlank()
                ? null : command.observacao().strip();
        Renovacao renovacao = RegraNegocioException.executar(() -> new Renovacao(contrato, numero,
                command.dataRenovacao(), command.periodoInicio(), command.periodoFim(),
                contrato.getValorMensalidade(), novaMensalidade, observacao));
        String motivo = command.motivo() == null || command.motivo().isBlank()
                ? "Renovação " + numero : command.motivo().strip();

        try {
            renovacaoRepository.saveAndFlush(renovacao);
            contextoHistorico.executar(motivo, renovacao.getId(), () -> {
                contrato.setDataFim(command.periodoFim());
                if (novaMensalidade != null) {
                    contrato.setValorMensalidade(novaMensalidade);
                }
            });
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
        comissaoMensalService.depoisDeAlterar(contrato);
        return RenovacaoMapper.paraResult(renovacao);
    }

    public RenovacaoResult buscarPorId(Long id) {
        Objects.requireNonNull(id, "id");
        return renovacaoRepository.findById(id)
                .map(RenovacaoMapper::paraResult)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    /**
     * Renovacoes do contrato em ordem cronologica de registro (o numero e atribuido em
     * sequencia, sob lock, no momento do registro).
     */
    public List<RenovacaoResult> listarPorContrato(Long contratoId) {
        Objects.requireNonNull(contratoId, "contratoId");
        if (!contratoRepository.existsById(contratoId)) {
            throw new RecursoNaoEncontradoException("Contrato", contratoId);
        }
        return renovacaoRepository.findByContratoIdOrderByNumeroAsc(contratoId).stream()
                .map(RenovacaoMapper::paraResult)
                .toList();
    }
}
