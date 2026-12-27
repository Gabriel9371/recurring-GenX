package br.com.recurring_Genx.application.comissao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.venda.CriarVendaCommand;
import br.com.recurring_Genx.application.venda.FecharVendaCommand;
import br.com.recurring_Genx.application.venda.VendaFechadaResult;
import br.com.recurring_Genx.application.venda.VendaService;
import br.com.recurring_Genx.domain.enums.BaseCalculoComissao;
import br.com.recurring_Genx.domain.enums.StatusComissao;
import br.com.recurring_Genx.domain.enums.TipoCalculoComissao;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;
import br.com.recurring_Genx.infrastructure.persistence.VerificacaoParcelasComissao;

class ComissaoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-03-10");

    @Autowired
    private ComissaoService service;

    @Autowired
    private VendaService vendaService;

    @Autowired
    private TradutorErroPostgres tradutor;

    @Autowired
    private VerificacaoParcelasComissao verificacaoParcelas;

    @Autowired
    private TransactionTemplate transacao;

    private Long cliente;
    private Long recorrente;

    @BeforeEach
    void dados() {
        cliente = novoCliente();
        recorrente = novoProduto("RECORRENTE");
    }

    private VendaFechadaResult fecharMensal(Long produto, String mensalidade) {
        Long venda = vendaService.criar(new CriarVendaCommand(cliente, produto, null, null, null,
                new BigDecimal(mensalidade), null)).id();
        return vendaService.fechar(new FecharVendaCommand(venda, DIA, DIA));
    }

    @Test
    void geraComissaoPercentualComSnapshotEParcelasComResiduo() {
        Long regra = regraPercentualMensalidade(recorrente, "12.5", 3);

        ComissaoResult comissao = fecharMensal(recorrente, "1000.00").comissao();

        assertThat(comissao.status()).isEqualTo(StatusComissao.ATIVA);
        assertThat(comissao.valorBase()).isEqualByComparingTo("1000.00");
        assertThat(comissao.valorTotal()).isEqualByComparingTo("125.00");
        RegraAplicadaResult snapshot = comissao.regraAplicada();
        assertThat(snapshot.regraComissaoId()).isEqualTo(regra);
        assertThat(snapshot.baseCalculo()).isEqualTo(BaseCalculoComissao.MENSALIDADE);
        assertThat(snapshot.tipoCalculo()).isEqualTo(TipoCalculoComissao.PERCENTUAL);
        assertThat(snapshot.percentual()).isEqualByComparingTo("12.5");
        assertThat(snapshot.valorFixo()).isNull();
        assertThat(snapshot.quantidadeParcelas()).isEqualTo(3);
        assertThat(comissao.parcelas()).extracting(ParcelaComissaoResult::numero).containsExactly(1, 2, 3);
        assertThat(comissao.parcelas()).extracting(p -> p.valor().toPlainString())
                .containsExactly("41.66", "41.66", "41.68");
        assertThat(comissao.parcelas()).allMatch(p -> p.dataPrevistaPagamento().getDayOfMonth() == 20);

        // Persistido e confirmado: o que esta no banco e o mesmo que foi devolvido.
        assertThat(service.buscarPorId(comissao.id())).isEqualTo(comissao);
        assertThat(service.listarParcelas(comissao.id())).isEqualTo(comissao.parcelas());
        assertThat(jdbc.queryForObject("SELECT sum(valor) FROM parcela_comissao WHERE comissao_id = ?",
                BigDecimal.class, comissao.id())).isEqualByComparingTo("125.00");
    }

    @Test
    void valorIntegralEValorFixo() {
        novaRegra(recorrente, "MENSALIDADE", "VALOR_INTEGRAL", null, null, 1, INICIO_2026, null, true);
        assertThat(fecharMensal(recorrente, "89.90").comissao().valorTotal()).isEqualByComparingTo("89.90");

        Long outro = novoProduto("RECORRENTE");
        novaRegra(outro, "MENSALIDADE", "VALOR_FIXO", null, "50.00", 2, INICIO_2026, null, true);
        ComissaoResult fixo = fecharMensal(outro, "1000.00").comissao();
        assertThat(fixo.valorBase()).isEqualByComparingTo("1000.00");
        assertThat(fixo.valorTotal()).isEqualByComparingTo("50.00");
        assertThat(fixo.regraAplicada().valorFixo()).isEqualByComparingTo("50.00");
        assertThat(fixo.parcelas()).extracting(p -> p.valor().toPlainString()).containsExactly("25.00", "25.00");
    }

    @Test
    void baseDeCalculoEscolheOValorDaVenda() {
        Long produto = novoProduto("INICIAL_RECORRENTE");
        novaRegra(produto, "ADESAO", "PERCENTUAL", "50", null, 1, INICIO_2026, null, true);
        Long venda = vendaService.criar(new CriarVendaCommand(cliente, produto, null, null,
                new BigDecimal("500.00"), new BigDecimal("80.00"), null)).id();

        ComissaoResult comissao = vendaService.fechar(new FecharVendaCommand(venda, DIA, DIA)).comissao();

        assertThat(comissao.valorBase()).isEqualByComparingTo("500.00");
        assertThat(comissao.valorTotal()).isEqualByComparingTo("250.00");
    }

    @Test
    void usaARegraVigenteNaDataDaVendaEIgnoraInativas() {
        Long antiga = novaRegra(recorrente, "MENSALIDADE", "PERCENTUAL", "5", null, 1, INICIO_2026,
                LocalDate.parse("2026-02-28"), true);
        Long atual = novaRegra(recorrente, "MENSALIDADE", "PERCENTUAL", "10", null, 1,
                LocalDate.parse("2026-03-01"), null, true);
        novaRegra(recorrente, "MENSALIDADE", "PERCENTUAL", "90", null, 1, INICIO_2026, null, false);

        Long fevereiro = vendaService.criar(new CriarVendaCommand(cliente, recorrente, null, null, null,
                new BigDecimal("100.00"), null)).id();
        ComissaoResult deFevereiro = vendaService.fechar(new FecharVendaCommand(fevereiro,
                LocalDate.parse("2026-02-28"), DIA)).comissao();

        assertThat(deFevereiro.regraAplicada().regraComissaoId()).isEqualTo(antiga);
        assertThat(deFevereiro.valorTotal()).isEqualByComparingTo("5.00");
        assertThat(fecharMensal(recorrente, "100.00").comissao().regraAplicada().regraComissaoId())
                .isEqualTo(atual);
    }

    @Test
    void snapshotNaoMudaQuandoARegraMudaDepois() {
        Long regra = regraPercentualMensalidade(recorrente, "10", 1);
        ComissaoResult comissao = fecharMensal(recorrente, "100.00").comissao();
        String nomeOriginal = comissao.regraAplicada().nome();

        // Mudancas permitidas em regra ja usada: nome e fim da vigencia.
        jdbc.update("UPDATE regra_comissao SET nome = 'Renomeada', vigencia_fim = ? WHERE id = ?", DIA, regra);

        ComissaoResult relida = service.buscarPorId(comissao.id());
        assertThat(relida.regraAplicada().nome()).isEqualTo(nomeOriginal);
        assertThat(relida.regraAplicada().percentual()).isEqualByComparingTo("10");
        assertThat(relida.valorTotal()).isEqualByComparingTo("10.00");

        // Parametros de regra ja aplicada sao imutaveis no banco (tg_regra_comissao_validar).
        DataAccessException erro = catchThrowableOfType(DataAccessException.class,
                () -> jdbc.update("UPDATE regra_comissao SET percentual = 20 WHERE id = ?", regra));
        assertThat(tradutor.traduzir(erro)).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA));
    }

    @Test
    void geraComissaoDeVendaJaFechadaSemComissao() {
        regraPercentualMensalidade(recorrente, "10", 2);
        Long venda = vendaFechadaSemComissao(cliente, recorrente, null, null, "250.00", DIA);

        ComissaoResult comissao = service.gerar(new GerarComissaoCommand(venda));

        assertThat(comissao.valorTotal()).isEqualByComparingTo("25.00");
        assertThat(service.buscarPorVenda(venda)).contains(comissao);
    }

    @Test
    void rejeitaComissaoDuplicadaNoServiceENoBanco() {
        regraPercentualMensalidade(recorrente, "10", 1);
        VendaFechadaResult fechada = fecharMensal(recorrente, "100.00");
        Long venda = fechada.venda().id();

        assertThatThrownBy(() -> service.gerar(new GerarComissaoCommand(venda)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ja possui comissao");

        // Garantia final: uk_comissao_venda, mesmo sem a verificacao do service.
        Long regra = fechada.comissao().regraAplicada().regraComissaoId();
        DataAccessException erro = catchThrowableOfType(DataAccessException.class, () -> jdbc.update("""
                INSERT INTO comissao (venda_id, regra_comissao_id, regra_nome, regra_base_calculo,
                                      regra_tipo_calculo, regra_percentual, regra_quantidade_parcelas,
                                      valor_base, valor_total)
                SELECT ?, id, nome, base_calculo, tipo_calculo, percentual, quantidade_parcelas, 100, 10
                  FROM regra_comissao WHERE id = ?
                """, venda, regra));
        assertThat(tradutor.traduzir(erro)).isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
            assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.UNICIDADE);
            assertThat(e.getRestricao()).isEqualTo("uk_comissao_venda");
        });
        assertThat(comissoesDaVenda(venda)).isEqualTo(1);
    }

    @Test
    void rejeitaVendaNaoFechadaEReferenciasInexistentes() {
        regraPercentualMensalidade(recorrente, "10", 1);
        Long aberta = vendaEmNegociacao(cliente, recorrente, null, null, "100.00");

        assertThatThrownBy(() -> service.gerar(new GerarComissaoCommand(aberta)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("FECHADA");
        assertThatThrownBy(() -> service.gerar(new GerarComissaoCommand(999_999L)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorId(999_999L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarParcelas(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThat(service.buscarPorVenda(aberta)).isEmpty();
    }

    @Test
    void rejeitaQuandoNaoHaRegraValida() {
        // Sem regra.
        Long semRegra = vendaFechadaSemComissao(cliente, recorrente, null, null, "100.00", DIA);
        assertThatThrownBy(() -> service.gerar(new GerarComissaoCommand(semRegra)))
                .isInstanceOf(RegraNegocioException.class);

        // So regra inativa, ou de outro produto.
        novaRegra(recorrente, "MENSALIDADE", "PERCENTUAL", "10", null, 1, INICIO_2026, null, false);
        regraPercentualMensalidade(novoProduto("RECORRENTE"), "10", 1);
        assertThatThrownBy(() -> service.gerar(new GerarComissaoCommand(semRegra)))
                .isInstanceOf(RegraNegocioException.class);
        assertThat(comissoesDaVenda(semRegra)).isZero();
    }

    @Test
    void bancoRecusaRegraDeOutroProdutoESnapshotDivergente() {
        Long regraDeOutro = regraPercentualMensalidade(novoProduto("RECORRENTE"), "10", 1);
        Long venda = vendaFechadaSemComissao(cliente, recorrente, null, null, "100.00", DIA);

        DataAccessException erro = catchThrowableOfType(DataAccessException.class, () -> jdbc.update("""
                INSERT INTO comissao (venda_id, regra_comissao_id, regra_nome, regra_base_calculo,
                                      regra_tipo_calculo, regra_percentual, regra_quantidade_parcelas,
                                      valor_base, valor_total)
                SELECT ?, id, nome, base_calculo, tipo_calculo, percentual, quantidade_parcelas, 100, 10
                  FROM regra_comissao WHERE id = ?
                """, venda, regraDeOutro));
        assertThat(tradutor.traduzir(erro)).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO));

        Long regra = regraPercentualMensalidade(recorrente, "10", 1);
        DataAccessException snapshotErrado = catchThrowableOfType(DataAccessException.class, () -> jdbc.update("""
                INSERT INTO comissao (venda_id, regra_comissao_id, regra_nome, regra_base_calculo,
                                      regra_tipo_calculo, regra_percentual, regra_quantidade_parcelas,
                                      valor_base, valor_total)
                SELECT ?, id, nome, base_calculo, tipo_calculo, 99, quantidade_parcelas, 100, 99
                  FROM regra_comissao WHERE id = ?
                """, venda, regra));
        assertThat(snapshotErrado).hasMessageContaining("Snapshot");
        assertThat(comissoesDaVenda(venda)).isZero();
    }

    /**
     * Parcelas inconsistentes gravadas sem o service: o trigger diferido as recusa no
     * COMMIT e nada fica gravado.
     */
    @Test
    void bancoRecusaParcelasInconsistentesNoCommit() {
        Long regra = regraPercentualMensalidade(recorrente, "10", 2);
        Long venda = vendaFechadaSemComissao(cliente, recorrente, null, null, "100.00", DIA);

        Throwable erro = catchThrowable(() -> transacao.executeWithoutResult(status -> {
            Long comissao = inserirComissaoDeDezReais(venda, regra);
            jdbc.update("INSERT INTO parcela_comissao (comissao_id, numero, valor) VALUES (?, 1, 5.00)", comissao);
            jdbc.update("INSERT INTO parcela_comissao (comissao_id, numero, valor) VALUES (?, 2, 4.00)", comissao);
        }));

        assertThat(erro).hasRootCauseInstanceOf(PSQLException.class);
        assertThat(((PSQLException) rootCause(erro)).getSQLState()).isEqualTo("23514");
        assertThat(comissoesDaVenda(venda)).isZero();
    }

    /** {@link VerificacaoParcelasComissao} antecipa a mesma recusa para dentro da transacao. */
    @Test
    void verificacaoAntecipadaDetectaParcelasInconsistentesAntesDoCommit() {
        Long regra = regraPercentualMensalidade(recorrente, "10", 2);
        Long venda = vendaFechadaSemComissao(cliente, recorrente, null, null, "100.00", DIA);

        RuntimeException traduzida = transacao.execute(status -> {
            Long comissao = inserirComissaoDeDezReais(venda, regra);
            jdbc.update("INSERT INTO parcela_comissao (comissao_id, numero, valor) VALUES (?, 1, 10.00)", comissao);
            DataAccessException erro = catchThrowableOfType(DataAccessException.class,
                    verificacaoParcelas::verificarAgora);
            status.setRollbackOnly();
            return tradutor.traduzir(erro);
        });

        assertThat(traduzida).isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
            assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
            assertThat(e.getRestricao()).isNull();
        });
        assertThat(comissoesDaVenda(venda)).isZero();
    }

    @Test
    void cancelaComissaoDeFormaDefinitiva() {
        regraPercentualMensalidade(recorrente, "10", 1);
        ComissaoResult comissao = fecharMensal(recorrente, "100.00").comissao();

        assertThatThrownBy(() -> service.cancelar(new CancelarComissaoCommand(comissao.id(), DIA, " ")))
                .isInstanceOf(RegraNegocioException.class);

        ComissaoResult cancelada = service.cancelar(new CancelarComissaoCommand(comissao.id(), DIA, "erro"));
        assertThat(cancelada.status()).isEqualTo(StatusComissao.CANCELADA);
        assertThat(cancelada.motivoCancelamento()).isEqualTo("erro");
        assertThat(cancelada.parcelas()).hasSize(1);

        assertThatThrownBy(() -> service.cancelar(new CancelarComissaoCommand(comissao.id(), DIA, "de novo")))
                .isInstanceOf(RegraNegocioException.class);
    }

    private Long inserirComissaoDeDezReais(Long venda, Long regra) {
        return jdbc.queryForObject("""
                INSERT INTO comissao (venda_id, regra_comissao_id, regra_nome, regra_base_calculo,
                                      regra_tipo_calculo, regra_percentual, regra_quantidade_parcelas,
                                      valor_base, valor_total)
                SELECT ?, id, nome, base_calculo, tipo_calculo, percentual, quantidade_parcelas, 100, 10
                  FROM regra_comissao WHERE id = ?
                RETURNING id
                """, Long.class, venda, regra);
    }

    private static Throwable rootCause(Throwable erro) {
        Throwable atual = erro;
        while (atual.getCause() != null && atual.getCause() != atual) {
            atual = atual.getCause();
        }
        return atual;
    }
}
