package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.domain.entity.Comissao;
import br.com.recurring_Genx.domain.entity.Contrato;
import br.com.recurring_Genx.domain.entity.ParcelaComissao;
import br.com.recurring_Genx.domain.entity.RegraComissao;
import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.enums.StatusComissao;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;
import br.com.recurring_Genx.domain.repository.ComissaoRepository;
import br.com.recurring_Genx.domain.repository.ContratoRepository;
import br.com.recurring_Genx.domain.repository.ContratoRepository.MensalidadeAtiva;
import br.com.recurring_Genx.domain.repository.HistoricoContratoRepository;
import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository;
import br.com.recurring_Genx.domain.repository.RegraComissaoRepository;
import br.com.recurring_Genx.domain.repository.VendaRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Comissao mensal sobre a mensalidade do contrato, pela regra recorrente do produto
 * vigente na data da venda.
 *
 * <p>Enquanto o contrato esta ATIVO, ha uma comissao por mes, do inicio do contrato ate o
 * proximo dia de recebimento. O fim da vigencia do contrato nao interrompe: so suspender
 * ou cancelar. A geracao e idempotente (uma por venda e competencia) e roda sob o lock do
 * contrato, tanto na rotina periodica ({@link GeracaoComissaoMensal}) quanto nas
 * alteracoes do contrato.
 */
@Service
public class ComissaoMensalService {

    private static final String MOTIVO_CANCELAMENTO = "Contrato cancelado";

    private final ComissaoRepository comissaoRepository;
    private final ParcelaComissaoRepository parcelaRepository;
    private final RegraComissaoRepository regraRepository;
    private final ContratoRepository contratoRepository;
    private final HistoricoContratoRepository historicoRepository;
    private final VendaRepository vendaRepository;
    private final CalendarioRecebimento calendario;
    private final TradutorErroPostgres tradutorErro;

    public ComissaoMensalService(ComissaoRepository comissaoRepository, ParcelaComissaoRepository parcelaRepository,
            RegraComissaoRepository regraRepository, ContratoRepository contratoRepository,
            HistoricoContratoRepository historicoRepository, VendaRepository vendaRepository,
            CalendarioRecebimento calendario, TradutorErroPostgres tradutorErro) {
        this.comissaoRepository = comissaoRepository;
        this.parcelaRepository = parcelaRepository;
        this.regraRepository = regraRepository;
        this.contratoRepository = contratoRepository;
        this.historicoRepository = historicoRepository;
        this.vendaRepository = vendaRepository;
        this.calendario = calendario;
        this.tradutorErro = tradutorErro;
    }

    /** Comissoes mensais da venda, da mais recente para a mais antiga. */
    @Transactional(readOnly = true)
    public List<ComissaoMensalResult> listarPorVenda(Long vendaId) {
        Objects.requireNonNull(vendaId, "vendaId");
        if (!vendaRepository.existsById(vendaId)) {
            throw new RecursoNaoEncontradoException("Venda", vendaId);
        }
        return parcelaRepository.findMensais(vendaId).stream()
                .map(m -> new ComissaoMensalResult(m.getComissaoId(), m.getParcelaId(), m.getDataPrevista(),
                        m.getValorBase(), m.getValor(), m.getValorRecebido(), StatusComissao.valueOf(m.getStatus())))
                .toList();
    }

    /** Quanto os contratos ATIVOS somam por mes, em mensalidades e em comissao. */
    @Transactional(readOnly = true)
    public RecorrenciaResult resumirRecorrencia() {
        List<MensalidadeAtiva> ativos = contratoRepository.findMensalidadesAtivas();
        BigDecimal mensalidades = BigDecimal.ZERO;
        BigDecimal comissao = BigDecimal.ZERO;
        for (MensalidadeAtiva ativo : ativos) {
            if (ativo.getMensalidade() == null) {
                continue;
            }
            mensalidades = mensalidades.add(ativo.getMensalidade());
            RegraComissao regra = ativo.getRegra();
            if (regra != null && ativo.getDataInicio() != null) {
                comissao = comissao.add(total(regra.getTipoCalculo(), regra.getPercentual(), regra.getValorFixo(),
                        ativo.getMensalidade()));
            }
        }
        return new RecorrenciaResult(ativos.size(), mensalidades, comissao);
    }

    /** Gera os meses que faltam do contrato, ate o proximo dia de recebimento. */
    @Transactional
    public void gerarPendentes(Long contratoId) {
        Contrato contrato = contratoRepository.findByIdParaAtualizacao(contratoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato", contratoId));
        gravar(() -> gerar(contrato, calendario.proximo(LocalDate.now())));
    }

    /**
     * Chamado com o contrato travado, antes de alterar mensalidade ou status: garante que os
     * meses ja vencidos fiquem com os dados que valiam ate aqui.
     */
    @Transactional
    public void antesDeAlterar(Contrato contrato) {
        gravar(() -> gerar(contrato, LocalDate.now()));
    }

    /**
     * Chamado depois da alteracao: os meses ainda nao vencidos nem recebidos acompanham a nova
     * mensalidade ou, com o contrato cancelado, sao cancelados.
     */
    @Transactional
    public void depoisDeAlterar(Contrato contrato) {
        LocalDate hoje = LocalDate.now();
        gravar(() -> {
            Long vendaId = contrato.getVenda().getId();
            if (contrato.getStatus() == StatusContrato.CANCELADO) {
                parcelaRepository.findMensaisNaoRecebidas(vendaId, hoje.plusDays(1))
                        .forEach(p -> p.getComissao().cancelar(hoje, MOTIVO_CANCELAMENTO));
                comissaoRepository.flush();
            } else {
                parcelaRepository.findMensaisNaoRecebidas(vendaId, hoje)
                        .forEach(p -> recalcular(p, contrato.getValorMensalidade()));
                comissaoRepository.flush();
                gerar(contrato, calendario.proximo(hoje));
            }
        });
    }

    private void gerar(Contrato contrato, LocalDate limite) {
        BigDecimal mensalidade = contrato.getValorMensalidade();
        if (contrato.getStatus() != StatusContrato.ATIVO || contrato.getDataInicio() == null || mensalidade == null) {
            return;
        }
        Venda venda = contrato.getVenda();
        Optional<RegraComissao> encontrada = regraRepository.findVigente(venda.getProduto().getId(),
                venda.getDataVenda(), true);
        if (encontrada.isEmpty()) {
            return;
        }
        RegraComissao regra = encontrada.get();
        BigDecimal total = total(regra.getTipoCalculo(), regra.getPercentual(), regra.getValorFixo(), mensalidade);
        if (total.signum() <= 0) {
            return; // mensalidade isenta: nao ha o que receber
        }
        Set<LocalDate> geradas = comissaoRepository.findCompetencias(venda.getId());
        for (LocalDate previsao = calendario.proximo(inicioDaContagem(contrato)); !previsao.isAfter(limite);
                previsao = previsao.plusMonths(1)) {
            if (geradas.contains(previsao.withDayOfMonth(1))) {
                continue;
            }
            Comissao comissao = comissaoRepository.saveAndFlush(
                    Comissao.mensal(venda, regra, previsao, mensalidade, total));
            ParcelaComissao parcela = new ParcelaComissao(comissao, 1, total);
            parcela.setDataPrevistaPagamento(previsao);
            parcelaRepository.saveAndFlush(parcela);
        }
    }

    /** Inicio do contrato ou, se ele ja foi suspenso, a ultima reativacao: a pausa nao gera comissao. */
    private LocalDate inicioDaContagem(Contrato contrato) {
        LocalDate inicio = contrato.getDataInicio();
        return historicoRepository.findUltimaReativacao(contrato.getId())
                .map(momento -> momento.atZoneSameInstant(ZoneId.systemDefault()).toLocalDate())
                .filter(reativacao -> reativacao.isAfter(inicio))
                .orElse(inicio);
    }

    private static void recalcular(ParcelaComissao parcela, BigDecimal mensalidade) {
        Comissao comissao = parcela.getComissao();
        if (mensalidade == null || mensalidade.compareTo(comissao.getValorBase()) == 0) {
            return;
        }
        BigDecimal total = total(comissao.getRegraTipoCalculo(), comissao.getRegraPercentual(),
                comissao.getRegraValorFixo(), mensalidade);
        if (total.signum() <= 0) {
            comissao.cancelar(LocalDate.now(), "Mensalidade isenta");
            return;
        }
        comissao.recalcular(mensalidade, total);
        parcela.setValor(total);
    }

    private static BigDecimal total(TipoCalculoComissao tipo, BigDecimal percentual,
            BigDecimal valorFixo, BigDecimal mensalidade) {
        return CalculoComissao.valorTotal(tipo, percentual, valorFixo, mensalidade);
    }

    private void gravar(Runnable escrita) {
        try {
            escrita.run();
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }
}
