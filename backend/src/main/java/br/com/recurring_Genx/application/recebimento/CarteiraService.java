package br.com.recurring_Genx.application.recebimento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository;
import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository.ParcelaDaCarteira;
import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository.ResumoDaCarteira;
import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository.TotaisDaCarteira;
import br.com.recurring_Genx.domain.repository.RecebimentoRepository;

/**
 * Consultas sobre as parcelas de todas as vendas: o que falta receber, o que atrasou e o
 * que ja entrou. So comissoes ATIVAS; parcela prevista para hoje ainda nao esta atrasada.
 */
@Service
@Transactional(readOnly = true)
public class CarteiraService {

    private static final String SEM_FILTRO = "TODAS";

    private final ParcelaComissaoRepository parcelaRepository;
    private final RecebimentoRepository recebimentoRepository;

    public CarteiraService(ParcelaComissaoRepository parcelaRepository, RecebimentoRepository recebimentoRepository) {
        this.parcelaRepository = parcelaRepository;
        this.recebimentoRepository = recebimentoRepository;
    }

    /** A receber: da mais antiga para a mais nova. Demais situacoes: da mais nova para a mais antiga. */
    public Page<ParcelaCarteiraResult> pesquisar(ParcelaFiltro filtro, Pageable pageable) {
        Objects.requireNonNull(filtro, "filtro");
        Objects.requireNonNull(pageable, "pageable");
        LocalDate hoje = LocalDate.now();
        return parcelaRepository.pesquisar(filtro.clienteId(), situacao(filtro), filtro.dataPrevistaDe(),
                filtro.dataPrevistaAte(), hoje, pageable).map(p -> paraResult(p, hoje));
    }

    public TotaisCarteiraResult somar(ParcelaFiltro filtro) {
        Objects.requireNonNull(filtro, "filtro");
        TotaisDaCarteira totais = parcelaRepository.somar(filtro.clienteId(), situacao(filtro),
                filtro.dataPrevistaDe(), filtro.dataPrevistaAte(), LocalDate.now());
        return new TotaisCarteiraResult(totais.getValor(), totais.getValorRecebido(),
                totais.getValor().subtract(totais.getValorRecebido()));
    }

    /** O recebido e o do mes corrente, pela data do recebimento. */
    public ResumoFinanceiroResult resumir() {
        LocalDate hoje = LocalDate.now();
        LocalDate inicioDoMes = hoje.withDayOfMonth(1);
        ResumoDaCarteira r = parcelaRepository.resumir(hoje);
        return new ResumoFinanceiroResult(r.getTotalAReceber(), r.getValorAtrasado(), r.getParcelasAtrasadas(),
                r.getProximaData(), r.getValorProximaData(),
                recebimentoRepository.somarLiquidoNoPeriodo(inicioDoMes, inicioDoMes.plusMonths(1).minusDays(1)));
    }

    private static String situacao(ParcelaFiltro filtro) {
        return filtro.situacao() == null ? SEM_FILTRO : filtro.situacao().name();
    }

    private static ParcelaCarteiraResult paraResult(ParcelaDaCarteira p, LocalDate hoje) {
        SituacaoParcelaResult situacao = CalculoFinanceiro.situacaoParcela(p.getParcelaId(), p.getComissaoId(),
                p.getNumero(), p.getValor(), p.getValorRecebido(), BigDecimal.ZERO);
        boolean atrasada = situacao.saldoRestante().signum() > 0 && p.getDataPrevista() != null
                && p.getDataPrevista().isBefore(hoje);
        return new ParcelaCarteiraResult(p.getParcelaId(), p.getComissaoId(), p.getVendaId(), p.getClienteId(),
                p.getClienteNome(), p.getProdutoNome(), p.getNumero(), p.getTotalParcelas(), p.getMensal(),
                p.getDataPrevista(), p.getValor(), p.getValorRecebido(), situacao.saldoRestante(),
                situacao.situacao(), atrasada);
    }
}
