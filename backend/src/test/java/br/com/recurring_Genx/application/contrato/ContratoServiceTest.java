package br.com.recurring_Genx.application.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.venda.CancelarVendaCommand;
import br.com.recurring_Genx.application.venda.VendaService;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

class ContratoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-03-10");

    @Autowired
    private ContratoService service;

    @Autowired
    private HistoricoContratoService historicoService;

    @Autowired
    private VendaService vendaService;

    @Autowired
    private TradutorErroPostgres tradutor;

    private Long cliente;
    private Long recorrente;

    @BeforeEach
    void dados() {
        cliente = novoCliente();
        recorrente = novoProduto("RECORRENTE");
    }

    private Long vendaFechada() {
        return vendaFechadaSemComissao(cliente, recorrente, null, null, "100.00", DIA);
    }

    private ContratoResult criarSimples(Long venda) {
        return service.criar(new CriarContratoCommand(venda, DIA, null, new BigDecimal("100.00"), null, null, null));
    }

    private List<HistoricoContratoResult> historico(Long contrato) {
        return historicoService.listarPorContrato(contrato, PageRequest.of(0, 100)).getContent();
    }

    private ViolacaoIntegridadeException traduzir(Runnable operacaoNoBanco) {
        DataAccessException erro = catchThrowableOfType(DataAccessException.class, operacaoNoBanco::run);
        assertThat(erro).as("o banco deveria recusar").isNotNull();
        RuntimeException traduzida = tradutor.traduzir(erro);
        assertThat(traduzida).isInstanceOf(ViolacaoIntegridadeException.class);
        return (ViolacaoIntegridadeException) traduzida;
    }

    @Test
    void criaContratoPendenteComHistoricoDeCriacao() {
        Long venda = vendaFechada();

        ContratoResult contrato = service.criar(new CriarContratoCommand(venda, DIA, LocalDate.parse("2026-12-31"),
                new BigDecimal("100.00"), 10, "  assinado  ", "  assinatura  "));

        assertThat(contrato.id()).isNotNull();
        assertThat(contrato.status()).isEqualTo(StatusContrato.PENDENTE);
        assertThat(contrato.vendaId()).isEqualTo(venda);
        assertThat(contrato.clienteId()).isEqualTo(cliente);
        assertThat(contrato.produtoId()).isEqualTo(recorrente);
        assertThat(contrato.diaVencimento()).isEqualTo(10);
        assertThat(contrato.observacao()).isEqualTo("assinado");
        assertThat(contrato.criadoEm()).isNotNull();
        assertThat(service.buscarPorId(contrato.id())).isEqualTo(contrato);

        assertThat(historico(contrato.id())).singleElement().satisfies(h -> {
            assertThat(h.descricao()).isEqualTo("Contrato criado");
            assertThat(h.motivo()).isEqualTo("assinatura");
            assertThat(h.statusAnterior()).isNull();
            assertThat(h.statusNovo()).isEqualTo(StatusContrato.PENDENTE);
            assertThat(h.valorMensalidadeNovo()).isEqualByComparingTo("100.00");
            assertThat(h.diaVencimentoNovo()).isEqualTo(10);
            assertThat(h.renovacaoId()).isNull();
        });
    }

    @Test
    void recusaVendaInvalidaNoServiceENoBanco() {
        Long emNegociacao = vendaEmNegociacao(cliente, recorrente, null, null, "100.00");
        Long unica = vendaFechadaSemComissao(cliente, novoProduto("UNICA"), "100.00", null, null, DIA);
        Long valida = vendaFechada();
        criarSimples(valida);

        assertThatThrownBy(() -> criarSimples(emNegociacao)).isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("FECHADA");
        assertThatThrownBy(() -> criarSimples(unica)).isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("recorrente");
        assertThatThrownBy(() -> criarSimples(valida)).isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já possui contrato");
        assertThatThrownBy(() -> criarSimples(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);

        // Garantias finais do banco, sem o service.
        assertThat(traduzir(() -> jdbc.update("INSERT INTO contrato (venda_id) VALUES (?)", emNegociacao))
                .getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(traduzir(() -> jdbc.update("INSERT INTO contrato (venda_id) VALUES (?)", unica)).getTipo())
                .isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
        assertThat(traduzir(() -> jdbc.update("INSERT INTO contrato (venda_id) VALUES (?)", valida))
                .getRestricao()).isEqualTo("uk_contrato_venda");
    }

    @Test
    void vendaVinculadaNaoPodeSerAlterada() {
        Long contrato = criarSimples(vendaFechada()).id();
        Long outraVenda = vendaFechada();

        // A aplicacao nao oferece essa alteracao (sem setter nem campo no Command); o banco a recusa.
        assertThat(traduzir(() -> jdbc.update("UPDATE contrato SET venda_id = ? WHERE id = ?", outraVenda,
                contrato)).getTipo()).isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA);
        assertThat(service.buscarPorId(contrato).vendaId()).isNotEqualTo(outraVenda);
    }

    @Test
    void atualizaCamposMutaveisRegistrandoHistoricoComMotivo() {
        ContratoResult criado = criarSimples(vendaFechada());

        ContratoResult atualizado = service.atualizar(new AtualizarContratoCommand(criado.id(), DIA,
                LocalDate.parse("2027-03-09"), new BigDecimal("120.00"), 5, "reajuste anual", "reajuste"));

        assertThat(atualizado.valorMensalidade()).isEqualByComparingTo("120.00");
        assertThat(atualizado.dataFim()).isEqualTo(LocalDate.parse("2027-03-09"));
        assertThat(atualizado.diaVencimento()).isEqualTo(5);
        assertThat(atualizado.observacao()).isEqualTo("reajuste anual");
        assertThat(atualizado.status()).isEqualTo(StatusContrato.PENDENTE);

        HistoricoContratoResult alteracao = historico(criado.id()).get(1);
        assertThat(alteracao.descricao()).isEqualTo("Alterado: valor_mensalidade, dia_vencimento, data_fim");
        assertThat(alteracao.motivo()).isEqualTo("reajuste");
        assertThat(alteracao.valorMensalidadeAnterior()).isEqualByComparingTo("100.00");
        assertThat(alteracao.valorMensalidadeNovo()).isEqualByComparingTo("120.00");
        assertThat(alteracao.dataInicioAnterior()).isEqualTo(alteracao.dataInicioNovo());
    }

    @Test
    void alterarSoAObservacaoNaoGeraHistorico() {
        ContratoResult criado = criarSimples(vendaFechada());

        ContratoResult atualizado = service.atualizar(new AtualizarContratoCommand(criado.id(), criado.dataInicio(),
                criado.dataFim(), criado.valorMensalidade(), criado.diaVencimento(), "so uma nota", "irrelevante"));

        assertThat(atualizado.observacao()).isEqualTo("so uma nota");
        assertThat(historico(criado.id())).hasSize(1);
    }

    @Test
    void transicoesDeStatusSoRespeitamAsRegrasDoBanco() {
        Long venda = vendaFechada();
        Long contrato = criarSimples(venda).id();

        // ATIVO exige dia de vencimento: recusado e nada muda.
        assertThatThrownBy(() -> service.alterarStatus(new AlterarStatusContratoCommand(contrato,
                StatusContrato.ATIVO, null)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_contrato_dia_vencimento_obrigatorio"));
        assertThat(service.buscarPorId(contrato).status()).isEqualTo(StatusContrato.PENDENTE);

        service.atualizar(new AtualizarContratoCommand(contrato, DIA, null, new BigDecimal("100.00"), 10, null,
                null));
        for (StatusContrato status : List.of(StatusContrato.ATIVO, StatusContrato.SUSPENSO, StatusContrato.ATIVO,
                StatusContrato.CANCELADO, StatusContrato.PENDENTE, StatusContrato.CANCELADO)) {
            assertThat(service.alterarStatus(new AlterarStatusContratoCommand(contrato, status, "teste")).status())
                    .isEqualTo(status);
        }
        assertThat(historico(contrato)).filteredOn(h -> h.descricao().equals("Alterado: status")).hasSize(6);

        // Com a venda cancelada, o contrato so pode continuar CANCELADO.
        vendaService.cancelar(new CancelarVendaCommand(venda, DIA, "desistencia"));
        assertThatThrownBy(() -> service.alterarStatus(new AlterarStatusContratoCommand(contrato,
                StatusContrato.ATIVO, null))).isInstanceOf(RegraNegocioException.class);
        assertThat(traduzir(() -> jdbc.update("UPDATE contrato SET status = 'ATIVO' WHERE id = ?", contrato))
                .getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
    }

    @Test
    void restricoesDeDiaDeVencimentoEPeriodo() {
        Long contrato = criarSimples(vendaFechada()).id();

        assertThatThrownBy(() -> service.atualizar(new AtualizarContratoCommand(contrato, DIA, null, null, 32,
                null, null))).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_contrato_dia_vencimento"));
        assertThatThrownBy(() -> service.atualizar(new AtualizarContratoCommand(contrato, DIA, null, null, 0,
                null, null))).isInstanceOf(ViolacaoIntegridadeException.class);
        assertThatThrownBy(() -> service.atualizar(new AtualizarContratoCommand(contrato, DIA, null, null, 70_000,
                null, null))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.atualizar(new AtualizarContratoCommand(contrato, DIA, DIA.minusDays(1),
                null, 10, null, null))).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("ck_contrato_periodo"));
        assertThatThrownBy(() -> service.atualizar(new AtualizarContratoCommand(contrato, DIA, null,
                new BigDecimal("1.001"), 10, null, null))).isInstanceOf(RegraNegocioException.class);
        assertThat(historico(contrato)).hasSize(1);
    }

    @Test
    void consultasEFiltros() {
        Long ativoId = criarSimples(vendaFechada()).id();
        service.atualizar(new AtualizarContratoCommand(ativoId, DIA, null, BigDecimal.TEN, 1, null, null));
        service.alterarStatus(new AlterarStatusContratoCommand(ativoId, StatusContrato.ATIVO, null));
        Long pendente1 = criarSimples(vendaFechada()).id();
        Long pendente2 = criarSimples(vendaFechada()).id();
        Long semContrato = vendaFechada();
        Long outroCliente = novoCliente();
        criarSimples(vendaFechadaSemComissao(outroCliente, recorrente, null, null, "50.00", DIA));

        assertThat(service.pesquisar(new ContratoFiltro(cliente, null, null), PageRequest.of(0, 2)).getTotalElements())
                .isEqualTo(3);
        assertThat(service.pesquisar(new ContratoFiltro(cliente, null, null), PageRequest.of(0, 10)).getContent())
                .extracting(ContratoResult::id).containsExactly(pendente2, pendente1, ativoId);
        assertThat(service.pesquisar(new ContratoFiltro(cliente, StatusContrato.PENDENTE, null), PageRequest.of(0, 10))
                .getContent()).extracting(ContratoResult::id).containsExactly(pendente2, pendente1);
        assertThat(service.pesquisar(new ContratoFiltro(cliente, StatusContrato.ATIVO, null), PageRequest.of(0, 10))
                .getContent()).singleElement().extracting(ContratoResult::clienteNome).asString()
                .startsWith("Cliente ");

        ContratoResult doAtivo = service.buscarPorId(ativoId);
        assertThat(service.buscarPorVenda(doAtivo.vendaId())).contains(doAtivo);
        assertThat(service.buscarPorVenda(semContrato)).isEmpty();
        assertThatThrownBy(() -> service.buscarPorVenda(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.alterarStatus(new AlterarStatusContratoCommand(999_999L,
                StatusContrato.ATIVO, null))).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void filtraPeloFimDaVigenciaComOQueTerminaAntesPrimeiro() {
        Long semFim = criarSimples(vendaFechada()).id();
        Long[] ids = new Long[3];
        int[] dias = { 40, 20, 5 };
        for (int i = 0; i < 3; i++) {
            ids[i] = criarSimples(vendaFechada()).id();
            service.atualizar(new AtualizarContratoCommand(ids[i], DIA, DIA.plusDays(dias[i]), BigDecimal.TEN, 1, null,
                    null));
        }

        assertThat(service.pesquisar(new ContratoFiltro(cliente, null, DIA.plusDays(20)), PageRequest.of(0, 10))
                .getContent()).extracting(ContratoResult::id).containsExactly(ids[2], ids[1]).doesNotContain(semFim);
    }
}
