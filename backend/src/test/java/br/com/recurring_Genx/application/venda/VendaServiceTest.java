package br.com.recurring_Genx.application.venda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.comissao.CancelarComissaoCommand;
import br.com.recurring_Genx.application.comissao.ComissaoService;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.negociacao.CriarNegociacaoCommand;
import br.com.recurring_Genx.application.negociacao.NegociacaoService;
import br.com.recurring_Genx.domain.enums.StatusVenda;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

class VendaServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-03-10");

    @Autowired
    private VendaService service;

    @Autowired
    private NegociacaoService negociacaoService;

    @Autowired
    private ComissaoService comissaoService;

    @Autowired
    private TradutorErroPostgres tradutor;

    private Long cliente;
    private Long recorrente;

    @BeforeEach
    void dados() {
        cliente = novoCliente();
        recorrente = novoProduto("RECORRENTE");
    }

    private VendaResult criarMensal(String mensalidade) {
        return service.criar(new CriarVendaCommand(cliente, recorrente, null, null, null,
                mensalidade == null ? null : new BigDecimal(mensalidade), null));
    }

    @Test
    void criaVendaIndependenteEmNegociacao() {
        VendaResult venda = service.criar(new CriarVendaCommand(cliente, recorrente, null, null, null,
                new BigDecimal("199.90"), "  primeira  "));

        assertThat(venda.id()).isNotNull();
        assertThat(venda.status()).isEqualTo(StatusVenda.EM_NEGOCIACAO);
        assertThat(venda.negociacaoId()).isNull();
        assertThat(venda.clienteId()).isEqualTo(cliente);
        assertThat(venda.produtoId()).isEqualTo(recorrente);
        assertThat(venda.produtoNome()).startsWith("Produto ");
        assertThat(venda.valorMensalidade()).isEqualByComparingTo("199.90");
        assertThat(venda.observacao()).isEqualTo("primeira");
        assertThat(venda.dataVenda()).isNull();
        assertThat(service.buscarPorId(venda.id())).isEqualTo(venda);
        assertThat(service.buscarComissao(venda.id())).isEmpty();
    }

    @Test
    void criaVendaDentroDeNegociacaoDoMesmoCliente() {
        Long negociacao = negociacaoService.criar(new CriarNegociacaoCommand(cliente, "Pacote", null, DIA)).id();

        VendaResult venda = service.criar(new CriarVendaCommand(cliente, recorrente, negociacao, null, null,
                new BigDecimal("50.00"), null));
        assertThat(venda.negociacaoId()).isEqualTo(negociacao);

        Long outroCliente = novoCliente();
        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(outroCliente, recorrente, negociacao, null,
                null, new BigDecimal("50.00"), null))).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void referenciasInexistentes() {
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarComissao(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(999_999L, recorrente, null, null, null,
                BigDecimal.TEN, null))).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(cliente, 999_999L, null, null, null,
                BigDecimal.TEN, null))).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(cliente, recorrente, 999_999L, null, null,
                BigDecimal.TEN, null))).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void recusaClienteOuProdutoInativoEmVendaNova() {
        Long clienteInativo = novoCliente();
        inativarCliente(clienteInativo);
        Long produtoInativo = novoProduto("RECORRENTE");
        inativarProduto(produtoInativo);

        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(clienteInativo, recorrente, null, null, null,
                BigDecimal.TEN, null))).isInstanceOf(RegraNegocioException.class).hasMessageContaining("inativo");
        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(cliente, produtoInativo, null, null, null,
                BigDecimal.TEN, null))).isInstanceOf(RegraNegocioException.class).hasMessageContaining("inativo");
    }

    @Test
    void edicaoMantemClienteEProdutoInativadosDepoisMasNaoAceitaEscolherOutroInativo() {
        VendaResult venda = criarMensal("100.00");
        Long outroCliente = novoCliente();
        Long outroProduto = novoProduto("RECORRENTE");
        inativarCliente(cliente);
        inativarCliente(outroCliente);
        inativarProduto(recorrente);
        inativarProduto(outroProduto);

        VendaResult mantida = service.atualizar(new AtualizarVendaCommand(venda.id(), cliente, recorrente, null,
                null, null, new BigDecimal("120.00"), null));
        assertThat(mantida.valorMensalidade()).isEqualByComparingTo("120.00");

        assertThatThrownBy(() -> service.atualizar(new AtualizarVendaCommand(venda.id(), outroCliente, recorrente,
                null, null, null, BigDecimal.TEN, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("inativo");
        assertThatThrownBy(() -> service.atualizar(new AtualizarVendaCommand(venda.id(), cliente, outroProduto,
                null, null, null, BigDecimal.TEN, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("inativo");
    }

    private void inativarCliente(Long id) {
        jdbc.update("UPDATE cliente SET ativo = false, inativado_em = now() WHERE id = ?", id);
    }

    private void inativarProduto(Long id) {
        jdbc.update("UPDATE produto SET ativo = false WHERE id = ?", id);
    }

    @Test
    void valoresIncompativeisComOModeloSaoRecusadosPeloBanco() {
        // Produto RECORRENTE nao aceita valor unico (fn_valores_venda_compativeis no tg_venda_validar).
        assertThatThrownBy(() -> service.criar(new CriarVendaCommand(cliente, recorrente, null,
                new BigDecimal("10.00"), null, null, null)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
                    assertThat(e.getRestricao()).isNull();
                });
        assertThatThrownBy(() -> criarMensal("-1.00"))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_venda_valores_nao_negativos"));
        assertThatThrownBy(() -> criarMensal("10.001")).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void atualizaDadosComerciaisEmNegociacao() {
        VendaResult venda = criarMensal("100.00");
        Long negociacao = negociacaoService.criar(new CriarNegociacaoCommand(cliente, "Pacote", null, DIA)).id();

        VendaResult atualizada = service.atualizar(new AtualizarVendaCommand(venda.id(), cliente, recorrente,
                negociacao, null, null, new BigDecimal("120.00"), "reajuste"));

        assertThat(atualizada.valorMensalidade()).isEqualByComparingTo("120.00");
        assertThat(atualizada.negociacaoId()).isEqualTo(negociacao);
        assertThat(atualizada.observacao()).isEqualTo("reajuste");

        VendaResult desvinculada = service.atualizar(new AtualizarVendaCommand(venda.id(), cliente, recorrente,
                null, null, null, new BigDecimal("120.00"), null));
        assertThat(desvinculada.negociacaoId()).isNull();
    }

    @Test
    void fechaVendaEGeraComissaoNaMesmaOperacao() {
        regraPercentualMensalidade(recorrente, "10", 2);
        VendaResult venda = criarMensal("300.00");

        VendaFechadaResult resultado = service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA.plusDays(1)));

        assertThat(resultado.venda().status()).isEqualTo(StatusVenda.FECHADA);
        assertThat(resultado.venda().dataVenda()).isEqualTo(DIA);
        assertThat(resultado.venda().dataFechamento()).isEqualTo(DIA.plusDays(1));
        assertThat(resultado.comissao().vendaId()).isEqualTo(venda.id());
        assertThat(resultado.comissao().valorTotal()).isEqualByComparingTo("30.00");
        assertThat(resultado.comissao().parcelas()).hasSize(2);

        assertThat(statusVenda(venda.id())).isEqualTo("FECHADA");
        assertThat(service.buscarComissao(venda.id())).contains(resultado.comissao());
    }

    @Test
    void bloqueiaAlteracaoComercialAposFechamentoMasPermiteObservacao() {
        regraPercentualMensalidade(recorrente, "10", 1);
        VendaResult venda = criarMensal("100.00");
        service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA));

        assertThatThrownBy(() -> service.atualizar(new AtualizarVendaCommand(venda.id(), cliente, recorrente, null,
                null, null, new BigDecimal("999.00"), null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
        assertThat(service.buscarPorId(venda.id()).valorMensalidade()).isEqualByComparingTo("100.00");

        assertThat(service.atualizarObservacao(new AtualizarObservacaoVendaCommand(venda.id(), "pago em dia"))
                .observacao()).isEqualTo("pago em dia");
    }

    @Test
    void bancoTambemCongelaDadosComerciaisDaVendaFechada() {
        regraPercentualMensalidade(recorrente, "10", 1);
        VendaResult venda = criarMensal("100.00");
        service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA));

        DataAccessException erro = catchThrowableOfType(DataAccessException.class,
                () -> jdbc.update("UPDATE venda SET valor_mensalidade = 1 WHERE id = ?", venda.id()));
        assertThat(tradutor.traduzir(erro)).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA));
    }

    @Test
    void perdeVendaETransicoesInvalidasSaoRecusadas() {
        VendaResult venda = criarMensal("100.00");

        assertThat(service.perder(venda.id()).status()).isEqualTo(StatusVenda.PERDIDA);

        assertThatThrownBy(() -> service.perder(venda.id())).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA)))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.cancelar(new CancelarVendaCommand(venda.id(), DIA, "desistiu")))
                .isInstanceOf(RegraNegocioException.class);
        assertThat(statusVenda(venda.id())).isEqualTo("PERDIDA");

        // A transicao tambem e barrada pelo banco (tg_venda_validar), mesmo sem o Java.
        assertThatThrownBy(() -> jdbc.update(
                "UPDATE venda SET status = 'EM_NEGOCIACAO' WHERE id = ?", venda.id()))
                .hasMessageContaining("Transicao de status");
    }

    @Test
    void fecharExigeDatasEValidaOrdemNoBanco() {
        regraPercentualMensalidade(recorrente, "10", 1);
        VendaResult venda = criarMensal("100.00");

        assertThatThrownBy(() -> service.fechar(new FecharVendaCommand(venda.id(), null, DIA)))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA.minusDays(1))))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_venda_data_venda_fechamento"));
        assertThat(statusVenda(venda.id())).isEqualTo("EM_NEGOCIACAO");
    }

    @Test
    void cancelaVendaEmNegociacao() {
        VendaResult venda = criarMensal("100.00");

        assertThatThrownBy(() -> service.cancelar(new CancelarVendaCommand(venda.id(), DIA, "  ")))
                .isInstanceOf(RegraNegocioException.class);

        VendaResult cancelada = service.cancelar(new CancelarVendaCommand(venda.id(), DIA, " cliente desistiu "));
        assertThat(cancelada.status()).isEqualTo(StatusVenda.CANCELADA);
        assertThat(cancelada.motivoCancelamento()).isEqualTo("cliente desistiu");
        assertThat(cancelada.dataCancelamento()).isEqualTo(DIA);
    }

    @Test
    void cancelarVendaFechadaExigeCancelarAComissaoAntes() {
        regraPercentualMensalidade(recorrente, "10", 1);
        VendaResult venda = criarMensal("100.00");
        VendaFechadaResult fechada = service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA));

        assertThatThrownBy(() -> service.cancelar(new CancelarVendaCommand(venda.id(), DIA, "erro")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("comissao ativa");
        assertThat(statusVenda(venda.id())).isEqualTo("FECHADA");

        comissaoService.cancelar(new CancelarComissaoCommand(fechada.comissao().id(), DIA, "venda desfeita"));
        assertThatThrownBy(() -> service.cancelar(new CancelarVendaCommand(venda.id(), DIA.minusDays(1), "erro")))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_venda_datas"));
        assertThat(service.cancelar(new CancelarVendaCommand(venda.id(), DIA, "erro")).status())
                .isEqualTo(StatusVenda.CANCELADA);
    }

    @Test
    void fechamentoEhDesfeitoQuandoNaoHaRegraVigente() {
        // Regra so a partir de abril: a venda de marco nao tem regra vigente.
        novaRegra(recorrente, "MENSALIDADE", "PERCENTUAL", "10", null, 1, LocalDate.parse("2026-04-01"), null,
                true);
        VendaResult venda = criarMensal("100.00");

        assertThatThrownBy(() -> service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Nenhuma regra de comissao");

        // O UPDATE para FECHADA chegou ao banco (flush) antes da falha e foi revertido.
        assertThat(statusVenda(venda.id())).isEqualTo("EM_NEGOCIACAO");
        assertThat(jdbc.queryForObject("SELECT data_venda FROM venda WHERE id = ?", LocalDate.class, venda.id()))
                .isNull();
        assertThat(comissoesDaVenda(venda.id())).isZero();
    }

    @Test
    void fechamentoEhDesfeitoQuandoOValorNaoComportaAsParcelas() {
        novaRegra(recorrente, "MENSALIDADE", "VALOR_INTEGRAL", null, null, 3, INICIO_2026, null, true);
        VendaResult venda = criarMensal("0.02");

        assertThatThrownBy(() -> service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA)))
                .isInstanceOf(RegraNegocioException.class);

        assertThat(statusVenda(venda.id())).isEqualTo("EM_NEGOCIACAO");
        assertThat(comissoesDaVenda(venda.id())).isZero();
    }

    @Test
    void fecharSemValorExigidoPeloModeloEhRecusadoPeloBanco() {
        regraPercentualMensalidade(recorrente, "10", 1);
        VendaResult venda = criarMensal(null);

        assertThatThrownBy(() -> service.fechar(new FecharVendaCommand(venda.id(), DIA, DIA)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO));
        assertThat(statusVenda(venda.id())).isEqualTo("EM_NEGOCIACAO");
    }

    @Test
    void pesquisaComFiltrosEPaginacao() {
        regraPercentualMensalidade(recorrente, "10", 1);
        Long outroProduto = novoProduto("UNICA");
        VendaResult marco = criarMensal("100.00");
        VendaResult abril = criarMensal("200.00");
        VendaResult aberta = criarMensal("300.00");
        VendaResult unica = service.criar(new CriarVendaCommand(cliente, outroProduto, null,
                new BigDecimal("50.00"), null, null, null));
        service.fechar(new FecharVendaCommand(marco.id(), DIA, DIA));
        service.fechar(new FecharVendaCommand(abril.id(), LocalDate.parse("2026-04-15"),
                LocalDate.parse("2026-04-15")));

        Page<VendaResult> doCliente = service.pesquisar(
                new VendaFiltro(cliente, null, null, null, null, null), PageRequest.of(0, 3));
        assertThat(doCliente.getTotalElements()).isEqualTo(4);
        assertThat(doCliente.getContent()).extracting(VendaResult::id)
                .containsExactly(unica.id(), aberta.id(), abril.id());

        assertThat(service.pesquisar(new VendaFiltro(cliente, null, null, StatusVenda.FECHADA, null, null),
                PageRequest.of(0, 10)).getContent())
                .extracting(VendaResult::id).containsExactlyInAnyOrder(marco.id(), abril.id());
        assertThat(service.pesquisar(new VendaFiltro(cliente, null, null, null, LocalDate.parse("2026-04-01"),
                LocalDate.parse("2026-04-30")), PageRequest.of(0, 10)).getContent())
                .extracting(VendaResult::id).containsExactly(abril.id());
        assertThat(service.pesquisar(new VendaFiltro(null, outroProduto, null, null, null, null),
                PageRequest.of(0, 10)).getContent())
                .extracting(VendaResult::id).containsExactly(unica.id());
        assertThat(service.pesquisar(new VendaFiltro(cliente, null, null, StatusVenda.EM_NEGOCIACAO, null, null),
                PageRequest.of(0, 10)).getContent())
                .extracting(VendaResult::id).containsExactlyInAnyOrder(aberta.id(), unica.id());
    }
}
