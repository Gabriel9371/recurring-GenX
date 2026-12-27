package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.domain.entity.Comissao;
import br.com.recurring_Genx.domain.entity.ParcelaComissao;
import br.com.recurring_Genx.domain.entity.RegraComissao;
import br.com.recurring_Genx.domain.entity.Venda;
import br.com.recurring_Genx.domain.enums.StatusVenda;
import br.com.recurring_Genx.domain.repository.ComissaoRepository;
import br.com.recurring_Genx.domain.repository.ParcelaComissaoRepository;
import br.com.recurring_Genx.domain.repository.RegraComissaoRepository;
import br.com.recurring_Genx.domain.repository.VendaRepository;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;
import br.com.recurring_Genx.infrastructure.persistence.VerificacaoParcelasComissao;

/**
 * Casos de uso de comissao.
 *
 * <p>O service antecipa os erros previsiveis (venda nao fechada, comissao duplicada,
 * sem regra vigente, valor insuficiente para as parcelas). O PostgreSQL continua sendo
 * a autoridade: {@code tg_comissao_validar} confere venda, regra e snapshot, e a soma
 * e numeracao das parcelas sao conferidas por triggers diferidos, antecipados aqui por
 * {@link VerificacaoParcelasComissao}.
 */
@Service
@Transactional(readOnly = true)
public class ComissaoService {

    private static final String RECURSO = "Comissão";

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ComissaoRepository comissaoRepository;
    private final ParcelaComissaoRepository parcelaRepository;
    private final VendaRepository vendaRepository;
    private final RegraComissaoRepository regraComissaoRepository;
    private final VerificacaoParcelasComissao verificacaoParcelas;
    private final CalendarioRecebimento calendario;
    private final TradutorErroPostgres tradutorErro;

    public ComissaoService(ComissaoRepository comissaoRepository, ParcelaComissaoRepository parcelaRepository,
            VendaRepository vendaRepository, RegraComissaoRepository regraComissaoRepository,
            VerificacaoParcelasComissao verificacaoParcelas, CalendarioRecebimento calendario,
            TradutorErroPostgres tradutorErro) {
        this.comissaoRepository = comissaoRepository;
        this.parcelaRepository = parcelaRepository;
        this.vendaRepository = vendaRepository;
        this.regraComissaoRepository = regraComissaoRepository;
        this.verificacaoParcelas = verificacaoParcelas;
        this.calendario = calendario;
        this.tradutorErro = tradutorErro;
    }

    /**
     * Gera a comissao e as parcelas de uma venda FECHADA a partir da regra persistida
     * vigente na data da venda. Participa da transacao de quem chama (o fechamento da
     * venda): qualquer falha desfaz tudo.
     */
    @Transactional
    public ComissaoResult gerar(GerarComissaoCommand command) {
        Objects.requireNonNull(command, "command");
        Long vendaId = Objects.requireNonNull(command.vendaId(), "vendaId");
        Venda venda = vendaRepository.findById(vendaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Venda", vendaId));
        if (venda.getStatus() != StatusVenda.FECHADA) {
            throw new RegraNegocioException(
                    "Comissão exige venda FECHADA (venda " + vendaId + " está " + venda.getStatus() + ")");
        }
        if (comissaoRepository.existsByVendaIdAndCompetenciaIsNull(vendaId)) {
            throw new RegraNegocioException("Venda " + vendaId + " já possui comissão");
        }
        RegraComissao regra = regraComissaoRepository.findVigente(venda.getProduto().getId(), venda.getDataVenda(),
                false).orElseThrow(() -> semRegra(venda));

        BigDecimal valorBase = CalculoComissao.valorBase(regra.getBaseCalculo(), venda);
        BigDecimal valorTotal = CalculoComissao.valorTotal(regra.getTipoCalculo(), regra.getPercentual(),
                regra.getValorFixo(), valorBase);
        List<BigDecimal> valoresParcelas = CalculoComissao.dividirEmParcelas(valorTotal,
                regra.getQuantidadeParcelas());
        exigirSomaIgualAoTotal(valoresParcelas, valorTotal);

        try {
            // O construtor copia o snapshot da regra persistida carregada acima.
            Comissao comissao = comissaoRepository.saveAndFlush(new Comissao(venda, regra, valorBase, valorTotal));
            List<ParcelaComissao> parcelas = new ArrayList<>(valoresParcelas.size());
            LocalDate primeira = calendario.proximo(venda.getDataFechamento());
            for (int i = 0; i < valoresParcelas.size(); i++) {
                ParcelaComissao parcela = new ParcelaComissao(comissao, i + 1, valoresParcelas.get(i));
                parcela.setDataPrevistaPagamento(primeira.plusMonths(i));
                parcelas.add(parcela);
            }
            parcelaRepository.saveAllAndFlush(parcelas);
            verificacaoParcelas.verificarAgora();
            return ComissaoMapper.paraResult(comissao, parcelas);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
    }

    /**
     * Comissao do fechamento da venda. Vazio quando o produto so tem regra mensal na data da
     * venda: a comissao vira com o contrato.
     *
     * @throws RegraNegocioException se nao ha nenhuma regra vigente
     */
    @Transactional
    public Optional<ComissaoResult> gerarNoFechamento(Venda venda) {
        Long produtoId = venda.getProduto().getId();
        if (regraComissaoRepository.findVigente(produtoId, venda.getDataVenda(), false).isEmpty()
                && regraComissaoRepository.findVigente(produtoId, venda.getDataVenda(), true).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(gerar(new GerarComissaoCommand(venda.getId())));
    }

    public ComissaoResult buscarPorId(Long id) {
        Comissao comissao = carregar(id);
        return ComissaoMapper.paraResult(comissao, parcelaRepository.findByComissaoIdOrderByNumeroAsc(id));
    }

    /**
     * Comissao do fechamento da venda, se houver (as mensais estao em {@link ComissaoMensalService}).
     *
     * @throws RecursoNaoEncontradoException se a venda nao existe
     */
    public Optional<ComissaoResult> buscarPorVenda(Long vendaId) {
        Objects.requireNonNull(vendaId, "vendaId");
        if (!vendaRepository.existsById(vendaId)) {
            throw new RecursoNaoEncontradoException("Venda", vendaId);
        }
        return comissaoRepository.findByVendaIdAndCompetenciaIsNull(vendaId)
                .map(c -> ComissaoMapper.paraResult(c, parcelaRepository.findByComissaoIdOrderByNumeroAsc(c.getId())));
    }

    public List<ParcelaComissaoResult> listarParcelas(Long comissaoId) {
        Objects.requireNonNull(comissaoId, "comissaoId");
        if (!comissaoRepository.existsById(comissaoId)) {
            throw new RecursoNaoEncontradoException(RECURSO, comissaoId);
        }
        return parcelaRepository.findByComissaoIdOrderByNumeroAsc(comissaoId).stream()
                .map(ComissaoMapper::paraResult)
                .toList();
    }

    /**
     * Cancela a comissao (definitivo). Necessario antes de cancelar uma venda fechada.
     * O banco recusa se ja houver valor recebido liquido nas parcelas.
     */
    @Transactional
    public ComissaoResult cancelar(CancelarComissaoCommand command) {
        Objects.requireNonNull(command, "command");
        Comissao comissao = carregar(command.id());
        String motivo = command.motivo() == null ? null : command.motivo().strip();
        RegraNegocioException.executar(() -> comissao.cancelar(command.dataCancelamento(), motivo));
        try {
            comissaoRepository.saveAndFlush(comissao);
        } catch (DataAccessException e) {
            throw tradutorErro.traduzir(e);
        }
        return ComissaoMapper.paraResult(comissao, parcelaRepository.findByComissaoIdOrderByNumeroAsc(comissao.getId()));
    }

    private Comissao carregar(Long id) {
        Objects.requireNonNull(id, "id");
        return comissaoRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException(RECURSO, id));
    }

    /**
     * Conferencia antecipada da soma (o banco confere de novo no COMMIT). Uma
     * divergencia aqui e defeito do calculo, nao erro do usuario.
     */
    private static RegraNegocioException semRegra(Venda venda) {
        return new RegraNegocioException("Nenhuma regra de comissão de " + venda.getProduto().getNome()
                + " vale em " + venda.getDataVenda().format(DATA)
                + ". Em Produtos e categorias, abra o produto e cadastre uma regra com início até essa data.");
    }

    private static void exigirSomaIgualAoTotal(List<BigDecimal> parcelas, BigDecimal total) {
        BigDecimal soma = parcelas.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (soma.compareTo(total) != 0) {
            throw new IllegalStateException("Soma das parcelas (" + soma + ") difere do total da comissão (" + total + ")");
        }
    }
}
