package br.com.recurring_Genx.application.estorno;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.recebimento.CalculoFinanceiro;
import br.com.recurring_Genx.domain.entity.Estorno;
import br.com.recurring_Genx.domain.entity.Recebimento;
import br.com.recurring_Genx.domain.repository.EstornoRepository;
import br.com.recurring_Genx.domain.repository.RecebimentoRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Casos de uso de estorno. Estornos sao append-only e nunca alteram o recebimento
 * original; um recebimento aceita varios estornos parciais ate o seu valor.
 *
 * <p>Concorrencia: o registro trava o recebimento ({@code SELECT ... FOR UPDATE})
 * antes de somar os estornos, o mesmo lock de {@code tg_estorno_recebimento_validar}.
 * Dois estornos do mesmo recebimento nunca consomem o mesmo saldo estornavel. Um
 * estorno so aumenta o saldo da parcela, por isso a parcela nao precisa ser travada.
 */
@Service
@Transactional(readOnly = true)
public class EstornoService {

    private static final String RECURSO = "Estorno";

    private final EstornoRepository estornoRepository;
    private final RecebimentoRepository recebimentoRepository;
    private final TradutorErroPostgres tradutorErro;

    public EstornoService(EstornoRepository estornoRepository, RecebimentoRepository recebimentoRepository,
            TradutorErroPostgres tradutorErro) {
        this.estornoRepository = estornoRepository;
        this.recebimentoRepository = recebimentoRepository;
        this.tradutorErro = tradutorErro;
    }

    /**
     * Registra estorno parcial ou total, limitado ao saldo estornavel do recebimento
     * (valor - estornos anteriores) e com data nao anterior a do recebimento. O banco
     * confere as mesmas regras.
     */
    @Transactional
    public EstornoResult registrar(RegistrarEstornoCommand command) {
        Objects.requireNonNull(command, "command");
        Long recebimentoId = Objects.requireNonNull(command.recebimentoId(), "recebimentoId");
        CalculoFinanceiro.exigirPrecisaoMonetaria(command.valor());

        // 1. Lock antes de somar os estornos.
        Recebimento recebimento = recebimentoRepository.findByIdParaEstorno(recebimentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Recebimento", recebimentoId));

        String motivo = command.motivo() == null ? null : command.motivo().strip();
        Estorno estorno = RegraNegocioException.executar(
                () -> new Estorno(recebimento, command.valor(), command.dataEstorno(), motivo));

        // 2. Validacao antecipada, com valores lidos depois do lock.
        if (estorno.getDataEstorno().isBefore(recebimento.getDataRecebimento())) {
            throw new RegraNegocioException("Data do estorno (" + estorno.getDataEstorno()
                    + ") anterior a data do recebimento " + recebimentoId + " (" + recebimento.getDataRecebimento() + ")");
        }
        BigDecimal saldoEstornavel = CalculoFinanceiro.liquido(recebimento.getValor(),
                estornoRepository.somarPorRecebimento(recebimentoId));
        if (estorno.getValor().compareTo(saldoEstornavel) > 0) {
            throw new RegraNegocioException("Estorno de " + estorno.getValor()
                    + " ultrapassa o saldo estornavel do recebimento " + recebimentoId + " (" + saldoEstornavel + ")");
        }

        // 3. Persistencia com flush: a validacao do banco e traduzida aqui.
        try {
            estornoRepository.saveAndFlush(estorno);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
        return EstornoMapper.paraResult(estorno);
    }

    public EstornoResult buscarPorId(Long id) {
        Objects.requireNonNull(id, "id");
        return estornoRepository.findById(id)
                .map(EstornoMapper::paraResult)
                .orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    /** Estornos do recebimento, por ordem de registro. */
    public List<EstornoResult> listarPorRecebimento(Long recebimentoId) {
        Objects.requireNonNull(recebimentoId, "recebimentoId");
        if (!recebimentoRepository.existsById(recebimentoId)) {
            throw new RecursoNaoEncontradoException("Recebimento", recebimentoId);
        }
        return estornoRepository.findByRecebimentoIdOrderByIdAsc(recebimentoId).stream()
                .map(EstornoMapper::paraResult)
                .toList();
    }
}
