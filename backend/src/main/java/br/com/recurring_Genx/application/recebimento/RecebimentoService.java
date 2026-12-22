package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.domain.entity.ParcelaComissao;
import br.com.recurring_Genx.domain.entity.Recebimento;
import br.com.recurring_Genx.domain.enums.StatusComissao;
import br.com.recurring_Genx.domain.repository.ComissaoRepository;
import br.com.recurring_Genx.domain.repository.EstornoRepository;
import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository;
import br.com.recurring_Genx.domain.repository.RecebimentoRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de recebimento. Recebimentos sao append-only: nao ha edicao nem
 * exclusao (correcoes sao feitas por estorno).
 *
 * <p>Concorrencia: o registro trava a parcela ({@code SELECT ... FOR UPDATE}) antes
 * de ler o status da comissao e somar o recebido, o mesmo lock que
 * {@code tg_recebimento_validar} usa. Dois recebimentos da mesma parcela nunca
 * consomem o mesmo saldo, e o cancelamento da comissao (que trava as parcelas) espera.
 * A comissao nao e travada aqui: o cancelamento trava comissao e depois parcelas, e
 * travar na ordem inversa criaria risco de deadlock.
 */
@Service
@Transactional(readOnly = true)
public class RecebimentoService {

    private static final String RECURSO = "Recebimento";

    private final RecebimentoRepository recebimentoRepository;
    private final EstornoRepository estornoRepository;
    private final ParcelaComissaoRepository parcelaRepository;
    private final ComissaoRepository comissaoRepository;
    private final TradutorErroPostgres tradutorErro;

    public RecebimentoService(RecebimentoRepository recebimentoRepository, EstornoRepository estornoRepository,
            ParcelaComissaoRepository parcelaRepository, ComissaoRepository comissaoRepository,
            TradutorErroPostgres tradutorErro) {
        this.recebimentoRepository = recebimentoRepository;
        this.estornoRepository = estornoRepository;
        this.parcelaRepository = parcelaRepository;
        this.comissaoRepository = comissaoRepository;
        this.tradutorErro = tradutorErro;
    }

    /**
     * Registra um recebimento parcial ou integral, limitado ao saldo restante da parcela
     * (valor da parcela - recebimentos + estornos). O banco confere o mesmo limite.
     */
    @Transactional
    public RecebimentoResult registrar(RegistrarRecebimentoCommand command) {
        Objects.requireNonNull(command, "command");
        Long parcelaId = Objects.requireNonNull(command.parcelaComissaoId(), "parcelaComissaoId");
        CalculoFinanceiro.exigirPrecisaoMonetaria(command.valor());

        // 1. Lock antes de qualquer leitura de saldo.
        ParcelaComissao parcela = parcelaRepository.findByIdParaRecebimento(parcelaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Parcela de comissao", parcelaId));

        // 2. Leituras feitas depois do lock: refletem o que ja foi confirmado por outras transacoes.
        if (parcelaRepository.findStatusComissao(parcelaId).orElseThrow() == StatusComissao.CANCELADA) {
            throw new RegraNegocioException("Comissao da parcela " + parcelaId + " cancelada: nao aceita recebimentos");
        }
        Recebimento recebimento = novoRecebimento(parcela, command);
        SituacaoParcelaResult situacao = situacao(parcela);
        if (recebimento.getValor().compareTo(situacao.saldoRestante()) > 0) {
            throw new RegraNegocioException("Recebimento de " + recebimento.getValor()
                    + " ultrapassa o saldo restante da parcela " + parcelaId + " (" + situacao.saldoRestante() + ")");
        }

        // 3. Persistencia com flush: a validacao do banco e traduzida aqui.
        try {
            recebimentoRepository.saveAndFlush(recebimento);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
        return RecebimentoMapper.paraResult(recebimento, BigDecimal.ZERO, recebimento.getValor());
    }

    public RecebimentoResult buscarPorId(Long id) {
        Objects.requireNonNull(id, "id");
        Recebimento recebimento = recebimentoRepository.findComParcelaById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
        BigDecimal estornado = estornoRepository.somarPorRecebimento(id);
        return RecebimentoMapper.paraResult(recebimento, estornado,
                CalculoFinanceiro.liquido(recebimento.getValor(), estornado));
    }

    /** Recebimentos da parcela, por data, cada um com o total estornado. */
    public List<RecebimentoResult> listarPorParcela(Long parcelaId) {
        Objects.requireNonNull(parcelaId, "parcelaId");
        if (!parcelaRepository.existsById(parcelaId)) {
            throw new RecursoNaoEncontradoException("Parcela de comissao", parcelaId);
        }
        return comTotaisEstornados(recebimentoRepository.findByParcela(parcelaId));
    }

    /** Recebimentos de todas as parcelas da comissao, por numero de parcela e data. */
    public List<RecebimentoResult> listarPorComissao(Long comissaoId) {
        Objects.requireNonNull(comissaoId, "comissaoId");
        if (!comissaoRepository.existsById(comissaoId)) {
            throw new RecursoNaoEncontradoException("Comissao", comissaoId);
        }
        return comTotaisEstornados(recebimentoRepository.findByComissao(comissaoId));
    }

    /** Valor, recebido, estornado, liquido, saldo e situacao derivada da parcela. */
    public SituacaoParcelaResult consultarSituacaoParcela(Long parcelaId) {
        Objects.requireNonNull(parcelaId, "parcelaId");
        ParcelaComissao parcela = parcelaRepository.findById(parcelaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Parcela de comissao", parcelaId));
        return situacao(parcela);
    }

    private SituacaoParcelaResult situacao(ParcelaComissao parcela) {
        return CalculoFinanceiro.situacaoParcela(parcela.getId(), parcela.getComissao().getId(), parcela.getNumero(),
                parcela.getValor(), recebimentoRepository.somarPorParcela(parcela.getId()),
                estornoRepository.somarPorParcela(parcela.getId()));
    }

    private List<RecebimentoResult> comTotaisEstornados(List<Recebimento> recebimentos) {
        if (recebimentos.isEmpty()) {
            return List.of();
        }
        Map<Long, BigDecimal> estornados = estornoRepository
                .somarPorRecebimentos(recebimentos.stream().map(Recebimento::getId).toList()).stream()
                .collect(Collectors.toMap(EstornoRepository.TotalEstornado::getRecebimentoId,
                        EstornoRepository.TotalEstornado::getTotal));
        return recebimentos.stream()
                .map(r -> {
                    BigDecimal estornado = estornados.getOrDefault(r.getId(), BigDecimal.ZERO);
                    return RecebimentoMapper.paraResult(r, estornado, CalculoFinanceiro.liquido(r.getValor(), estornado));
                })
                .toList();
    }

    private static Recebimento novoRecebimento(ParcelaComissao parcela, RegistrarRecebimentoCommand command) {
        String observacao = command.observacao() == null || command.observacao().isBlank()
                ? null : command.observacao().strip();
        return RegraNegocioException.executar(() -> new Recebimento(parcela, command.valor(),
                command.dataRecebimento(), observacao));
    }
}
