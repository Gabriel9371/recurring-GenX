package br.com.recurring_Genx.application.comissao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.catalogo.CadastroCatalogoService;
import br.com.recurring_Genx.application.catalogo.RegraComissaoCommand;
import br.com.recurring_Genx.application.contrato.AlterarStatusContratoCommand;
import br.com.recurring_Genx.application.contrato.AtualizarContratoCommand;
import br.com.recurring_Genx.application.contrato.ContratoService;
import br.com.recurring_Genx.application.contrato.CriarContratoCommand;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.recebimento.RecebimentoService;
import br.com.recurring_Genx.application.recebimento.RegistrarRecebimentoCommand;
import br.com.recurring_Genx.application.renovacao.RegistrarRenovacaoCommand;
import br.com.recurring_Genx.application.renovacao.RenovacaoService;
import br.com.recurring_Genx.application.venda.CriarVendaCommand;
import br.com.recurring_Genx.application.venda.FecharVendaCommand;
import br.com.recurring_Genx.application.venda.VendaFechadaResult;
import br.com.recurring_Genx.application.venda.VendaService;
import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.StatusComissao;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;

/** Datas relativas a hoje: a geracao vai ate o proximo dia 20. */
class ComissaoMensalServiceTest extends IntegracaoComercialTest {

    private static final CalendarioRecebimento CALENDARIO = new CalendarioRecebimento(20);

    @Autowired
    private ComissaoMensalService service;

    @Autowired
    private CadastroCatalogoService catalogo;

    @Autowired
    private VendaService vendas;

    @Autowired
    private ContratoService contratos;

    @Autowired
    private RenovacaoService renovacoes;

    @Autowired
    private RecebimentoService recebimentos;

    private final LocalDate hoje = LocalDate.now();
    private final LocalDate proximo = CALENDARIO.proximo(hoje);
    /** Contrato iniciado no dia de recebimento de dois meses antes: rende tres comissoes. */
    private final LocalDate inicio = proximo.minusMonths(2);

    private void regra(Long produto, BaseCalculoComissao base, TipoCalculoComissao tipo, String percentual,
            int parcelas, boolean recorrente) {
        catalogo.criarRegra(produto, new RegraComissaoCommand("Regra", null, base, tipo,
                percentual == null ? null : new BigDecimal(percentual), null, parcelas, LocalDate.of(2020, 1, 1), null,
                recorrente));
    }

    /** Produto de sistema: adesao integral em 2x e 5% da mensalidade por mes. */
    private VendaFechadaResult vendaDeSistema() {
        Long produto = novoProduto("INICIAL_RECORRENTE");
        regra(produto, BaseCalculoComissao.ADESAO, TipoCalculoComissao.VALOR_INTEGRAL, null, 2, false);
        regra(produto, BaseCalculoComissao.MENSALIDADE, TipoCalculoComissao.PERCENTUAL, "5", 1, true);
        Long venda = vendas.criar(new CriarVendaCommand(novoCliente(), produto, null, null, new BigDecimal("1000.00"),
                new BigDecimal("200.00"), null)).id();
        return vendas.fechar(new FecharVendaCommand(venda, inicio, inicio));
    }

    private Long contratoAtivo(Long venda) {
        Long contrato = contratos.criar(new CriarContratoCommand(venda, inicio, null, new BigDecimal("200.00"), 10, null,
                null)).id();
        assertThat(service.listarPorVenda(venda)).as("contrato pendente nao gera").isEmpty();
        status(contrato, StatusContrato.ATIVO);
        return contrato;
    }

    private void status(Long contrato, StatusContrato status) {
        contratos.alterarStatus(new AlterarStatusContratoCommand(contrato, status, null));
    }

    private void mudarMensalidade(Long contrato, String valor) {
        contratos.atualizar(new AtualizarContratoCommand(contrato, inicio, null, new BigDecimal(valor), 10, null, null));
    }

    private List<String> valores(Long venda) {
        return service.listarPorVenda(venda).stream().map(m -> m.valor().toPlainString()).toList();
    }

    @Test
    void sistemaRendeAdesaoEmDuasVezesNoDia20ECincoPorCentoPorMes() {
        VendaFechadaResult fechada = vendaDeSistema();
        Long venda = fechada.venda().id();
        assertThat(fechada.comissao().parcelas()).extracting(ParcelaComissaoResult::dataPrevistaPagamento)
                .containsExactly(inicio, inicio.plusMonths(1));
        assertThat(fechada.comissao().valorTotal()).isEqualByComparingTo("1000.00");

        Long contrato = contratoAtivo(venda);
        assertThat(service.listarPorVenda(venda)).extracting(ComissaoMensalResult::dataPrevista)
                .containsExactly(proximo, proximo.minusMonths(1), proximo.minusMonths(2));
        assertThat(valores(venda)).containsOnly("10.00");
        assertThat(vendas.buscarComissao(venda)).get().extracting(ComissaoResult::id)
                .isEqualTo(fechada.comissao().id());

        service.gerarPendentes(contrato);
        assertThat(service.listarPorVenda(venda)).as("idempotente").hasSize(3);
    }

    @Test
    void reajusteValeSoParaOMesQueAindaVaiVencer() {
        Long venda = vendaDeSistema().venda().id();
        Long contrato = contratoAtivo(venda);
        mudarMensalidade(contrato, "300.00");
        assertThat(valores(venda)).containsExactly("15.00", "10.00", "10.00");

        renovacoes.registrar(new RegistrarRenovacaoCommand(contrato, hoje, hoje, null, new BigDecimal("400.00"), null,
                null));
        assertThat(valores(venda)).containsExactly("20.00", "10.00", "10.00");
    }

    @Test
    void mesJaRecebidoNaoERecalculado() {
        Long venda = vendaDeSistema().venda().id();
        Long contrato = contratoAtivo(venda);
        ComissaoMensalResult mes = service.listarPorVenda(venda).getFirst();
        recebimentos.registrar(new RegistrarRecebimentoCommand(mes.parcelaId(), new BigDecimal("4.00"), hoje, null));

        mudarMensalidade(contrato, "300.00");
        assertThat(service.listarPorVenda(venda).getFirst()).satisfies(m -> {
            assertThat(m.valor()).isEqualByComparingTo("10.00");
            assertThat(m.valorRecebido()).isEqualByComparingTo("4.00");
        });
        assertThatThrownBy(() -> jdbc.update("UPDATE comissao SET valor_total = 1 WHERE id = ?", mes.comissaoId()))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void cancelarOContratoCancelaSoOMesQueAindaVaiVencer() {
        Long venda = vendaDeSistema().venda().id();
        Long contrato = contratoAtivo(venda);
        status(contrato, StatusContrato.CANCELADO);

        // Se hoje e o proprio dia 20, o mes ja venceu e continua devido.
        StatusComissao doProximo = proximo.isAfter(hoje) ? StatusComissao.CANCELADA : StatusComissao.ATIVA;
        assertThat(service.listarPorVenda(venda)).extracting(ComissaoMensalResult::status)
                .containsExactly(doProximo, StatusComissao.ATIVA, StatusComissao.ATIVA);
        service.gerarPendentes(contrato);
        assertThat(service.listarPorVenda(venda)).hasSize(3);
    }

    @Test
    void mesesSuspensosNaoGeramComissaoDepoisDaReativacao() {
        Long venda = vendaDeSistema().venda().id();
        Long contrato = contratos.criar(new CriarContratoCommand(venda, inicio, null, new BigDecimal("200.00"), 10, null,
                null)).id();
        status(contrato, StatusContrato.SUSPENSO);
        assertThat(service.listarPorVenda(venda)).isEmpty();
        status(contrato, StatusContrato.ATIVO);
        assertThat(service.listarPorVenda(venda)).extracting(ComissaoMensalResult::dataPrevista)
                .containsExactly(proximo);
    }

    @Test
    void produtoSoComRegraMensalFechaSemComissaoNoFechamento() {
        Long produto = novoProduto("RECORRENTE");
        regra(produto, BaseCalculoComissao.MENSALIDADE, TipoCalculoComissao.PERCENTUAL, "5", 1, true);
        Long venda = vendas.criar(new CriarVendaCommand(novoCliente(), produto, null, null, null,
                new BigDecimal("200.00"), null)).id();

        assertThat(vendas.fechar(new FecharVendaCommand(venda, inicio, inicio)).comissao()).isNull();
        contratoAtivo(venda);
        assertThat(service.listarPorVenda(venda)).hasSize(3);
    }

    @Test
    void regraMensalExigeMensalidadeEUmaParcela() {
        Long produto = novoProduto("INICIAL_RECORRENTE");
        assertThatThrownBy(() -> regra(produto, BaseCalculoComissao.ADESAO, TipoCalculoComissao.PERCENTUAL, "5", 1, true))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_regra_comissao_recorrente"));
        assertThatThrownBy(() -> regra(produto, BaseCalculoComissao.MENSALIDADE, TipoCalculoComissao.PERCENTUAL, "5", 2,
                true)).isInstanceOf(ViolacaoIntegridadeException.class);
    }

    /** Global: confere quanto cada valor muda com os contratos deste teste. */
    @Test
    void recorrenciaSomaSoContratosAtivos() {
        RecorrenciaResult antes = service.resumirRecorrencia();
        Long contrato = contratoAtivo(vendaDeSistema().venda().id());
        Long semRegraMensal = novoProduto("RECORRENTE");
        regra(semRegraMensal, BaseCalculoComissao.MENSALIDADE, TipoCalculoComissao.PERCENTUAL, "10", 1, false);
        Long venda = vendas.criar(new CriarVendaCommand(novoCliente(), semRegraMensal, null, null, null,
                new BigDecimal("90.00"), null)).id();
        vendas.fechar(new FecharVendaCommand(venda, inicio, inicio));
        contratoAtivo(venda);

        RecorrenciaResult depois = service.resumirRecorrencia();
        assertThat(depois.contratosAtivos() - antes.contratosAtivos()).isEqualTo(2);
        assertThat(depois.mensalidades().subtract(antes.mensalidades())).isEqualByComparingTo("400.00");
        assertThat(depois.comissaoMensal().subtract(antes.comissaoMensal())).isEqualByComparingTo("10.00");

        status(contrato, StatusContrato.SUSPENSO);
        assertThat(service.resumirRecorrencia().comissaoMensal()).isEqualByComparingTo(antes.comissaoMensal());
    }
}
