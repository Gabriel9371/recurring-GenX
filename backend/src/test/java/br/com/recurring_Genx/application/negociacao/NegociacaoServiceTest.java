package br.com.recurring_Genx.application.negociacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.venda.CriarVendaCommand;
import br.com.recurring_Genx.application.venda.FecharVendaCommand;
import br.com.recurring_Genx.application.venda.VendaResult;
import br.com.recurring_Genx.application.venda.VendaService;

class NegociacaoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-03-10");

    @Autowired
    private NegociacaoService service;

    @Autowired
    private VendaService vendaService;

    private Long cliente;
    private Long produto;

    @BeforeEach
    void dados() {
        cliente = novoCliente();
        produto = novoProduto("RECORRENTE");
    }

    private NegociacaoResult criar(Long clienteId, String titulo) {
        return service.criar(new CriarNegociacaoCommand(clienteId, titulo, null, DIA));
    }

    private VendaResult novaVenda(Long clienteId, Long negociacaoId) {
        return vendaService.criar(new CriarVendaCommand(clienteId, produto, negociacaoId, null, null,
                new BigDecimal("100.00"), null));
    }

    @Test
    void criaEBuscaNegociacaoComClienteResolvido() {
        NegociacaoResult criada = service.criar(new CriarNegociacaoCommand(cliente, "  Renovacao 2026  ",
                "  visita presencial ", DIA));

        assertThat(criada.id()).isNotNull();
        assertThat(criada.titulo()).isEqualTo("Renovacao 2026");
        assertThat(criada.descricao()).isEqualTo("visita presencial");
        assertThat(criada.clienteId()).isEqualTo(cliente);
        assertThat(criada.clienteNome()).startsWith("Cliente ");
        assertThat(criada.criadoEm()).isNotNull();
        assertThat(service.buscarPorId(criada.id())).isEqualTo(criada);
    }

    @Test
    void clienteInexistenteETituloEmBranco() {
        assertThatThrownBy(() -> criar(999_999L, "X")).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> criar(cliente, "   "))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
                    assertThat(e.getRestricao()).isEqualTo("ck_negociacao_titulo");
                });
    }

    @Test
    void negociacaoInexistente() {
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.atualizar(new AtualizarNegociacaoCommand(999_999L, "X", null, DIA)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarVendas(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        Long venda = novaVenda(cliente, null).id();
        assertThatThrownBy(() -> service.vincularVenda(new VincularVendaCommand(999_999L, venda)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void atualizaCamposPermitidos() {
        NegociacaoResult criada = criar(cliente, "Original");

        NegociacaoResult atualizada = service.atualizar(new AtualizarNegociacaoCommand(criada.id(), "Novo titulo",
                "detalhes", DIA.plusDays(5)));

        assertThat(atualizada.titulo()).isEqualTo("Novo titulo");
        assertThat(atualizada.descricao()).isEqualTo("detalhes");
        assertThat(atualizada.dataInicio()).isEqualTo(DIA.plusDays(5));
        assertThat(atualizada.clienteId()).isEqualTo(cliente);
        assertThat(atualizada.atualizadoEm()).isAfter(criada.atualizadoEm());
    }

    @Test
    void pesquisaPorClienteETituloComPaginacao() {
        criar(cliente, "Proposta ERP");
        criar(cliente, "Proposta Fiscal");
        criar(cliente, "Visita");
        criar(cliente, "100% desconto");
        criar(novoCliente(), "Proposta de outro cliente");

        Page<NegociacaoResult> propostas = service.pesquisar(new NegociacaoFiltro(cliente, "proposta"),
                PageRequest.of(0, 1));
        assertThat(propostas.getTotalElements()).isEqualTo(2);
        assertThat(propostas.getTotalPages()).isEqualTo(2);
        assertThat(propostas.getContent()).allMatch(n -> n.clienteId().equals(cliente));

        assertThat(service.pesquisar(new NegociacaoFiltro(cliente, null), PageRequest.of(0, 10))
                .getTotalElements()).isEqualTo(4);
        assertThat(service.pesquisar(new NegociacaoFiltro(cliente, "%"), PageRequest.of(0, 10)).getContent())
                .extracting(NegociacaoResult::titulo).containsExactly("100% desconto");
        assertThat(service.pesquisar(new NegociacaoFiltro(cliente, "_"), PageRequest.of(0, 10))
                .getTotalElements()).isZero();
    }

    @Test
    void vinculaVendasEConsultaAsAssociadas() {
        NegociacaoResult negociacao = criar(cliente, "Pacote");
        VendaResult primeira = novaVenda(cliente, negociacao.id());
        VendaResult avulsa = novaVenda(cliente, null);
        assertThat(avulsa.negociacaoId()).isNull();

        VendaResult vinculada = service.vincularVenda(new VincularVendaCommand(negociacao.id(), avulsa.id()));

        assertThat(vinculada.negociacaoId()).isEqualTo(negociacao.id());
        assertThat(service.listarVendas(negociacao.id()))
                .extracting(VendaResult::id).containsExactly(primeira.id(), avulsa.id());
        assertThat(service.listarVendas(criar(cliente, "Vazia").id())).isEmpty();
    }

    @Test
    void naoVinculaVendaDeOutroClienteNemVendaJaFechada() {
        NegociacaoResult negociacao = criar(cliente, "Pacote");
        VendaResult deOutro = novaVenda(novoCliente(), null);

        assertThatThrownBy(() -> service.vincularVenda(new VincularVendaCommand(negociacao.id(), deOutro.id())))
                .isInstanceOf(RegraNegocioException.class);

        regraPercentualMensalidade(produto, "10", 1);
        VendaResult fechada = novaVenda(cliente, null);
        vendaService.fechar(new FecharVendaCommand(fechada.id(), DIA, DIA));
        assertThatThrownBy(() -> service.vincularVenda(new VincularVendaCommand(negociacao.id(), fechada.id())))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("EM_NEGOCIACAO");
        assertThat(service.listarVendas(negociacao.id())).isEmpty();
    }

    @Test
    void bancoRecusaVendaComNegociacaoDeOutroCliente() {
        Long negociacao = criar(cliente, "Pacote").id();
        Long venda = vendaEmNegociacao(novoCliente(), produto, null, null, "10.00");

        // Sem passar pelo service: a FK composta (negociacao_id, cliente_id) e a garantia final.
        assertThatThrownBy(() -> jdbc.update("UPDATE venda SET negociacao_id = ? WHERE id = ?", negociacao, venda))
                .hasMessageContaining("fk_venda_negociacao");
    }
}
