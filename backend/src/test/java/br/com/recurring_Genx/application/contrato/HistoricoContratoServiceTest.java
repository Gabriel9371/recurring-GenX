package br.com.recurring_Genx.application.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.domain.enums.StatusContrato;
import br.com.recurring_Genx.domain.repository.HistoricoContratoRepository;
import br.com.recurring_Genx.infrastructure.persistence.ContextoHistoricoContrato;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

class HistoricoContratoServiceTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-03-10");

    @Autowired
    private HistoricoContratoService service;

    @Autowired
    private ContratoService contratoService;

    @Autowired
    private ContextoHistoricoContrato contexto;

    @Autowired
    private TradutorErroPostgres tradutor;

    @Autowired
    private TransactionTemplate transacao;

    private Long novoContrato() {
        Long venda = vendaFechadaSemComissao(novoCliente(), novoProduto("RECORRENTE"), null, null, "100.00", DIA);
        return contratoService.criar(new CriarContratoCommand(venda, DIA, null, new BigDecimal("100.00"), 10,
                null, "criacao")).id();
    }

    /** Valor efetivo de uma configuracao, com a mesma leitura dos triggers (vazio = ausente). */
    private String configuracao(String nome) {
        return jdbc.queryForObject("SELECT NULLIF(current_setting(?, true), '')", String.class, nome);
    }

    @Test
    void historicoCronologicoEPaginado() {
        Long contrato = novoContrato();
        contratoService.alterarStatus(new AlterarStatusContratoCommand(contrato, StatusContrato.ATIVO, "ativacao"));
        contratoService.atualizar(new AtualizarContratoCommand(contrato, DIA, null, new BigDecimal("150.00"), 10,
                null, "reajuste"));

        Page<HistoricoContratoResult> primeira = service.listarPorContrato(contrato, PageRequest.of(0, 2));
        assertThat(primeira.getTotalElements()).isEqualTo(3);
        assertThat(primeira.getContent()).extracting(HistoricoContratoResult::motivo)
                .containsExactly("criacao", "ativacao");
        assertThat(service.listarPorContrato(contrato, PageRequest.of(1, 2)).getContent())
                .singleElement().satisfies(h -> {
                    assertThat(h.motivo()).isEqualTo("reajuste");
                    assertThat(h.descricao()).isEqualTo("Alterado: valor_mensalidade");
                    assertThat(h.statusAnterior()).isEqualTo(StatusContrato.ATIVO);
                    assertThat(h.statusNovo()).isEqualTo(StatusContrato.ATIVO);
                });
        assertThat(primeira.getContent().get(1)).satisfies(h -> {
            assertThat(h.statusAnterior()).isEqualTo(StatusContrato.PENDENTE);
            assertThat(h.statusNovo()).isEqualTo(StatusContrato.ATIVO);
        });
    }

    @Test
    void historicoDeCadaContratoFicaNoProprioContrato() {
        Long a = novoContrato();
        Long b = novoContrato();
        contratoService.alterarStatus(new AlterarStatusContratoCommand(b, StatusContrato.SUSPENSO, null));

        assertThat(service.listarPorContrato(a, PageRequest.of(0, 10)).getContent())
                .singleElement().extracting(HistoricoContratoResult::contratoId).isEqualTo(a);
        assertThat(service.listarPorContrato(b, PageRequest.of(0, 10)).getContent())
                .hasSize(2).allMatch(h -> h.contratoId().equals(b));
        assertThatThrownBy(() -> service.listarPorContrato(999_999L, PageRequest.of(0, 10)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void aplicacaoNaoTemComoEscreverHistorico() {
        // Repositorio somente leitura: nenhum metodo de escrita exposto.
        assertThat(Arrays.stream(HistoricoContratoRepository.class.getMethods()).map(Method::getName))
                .noneMatch(nome -> nome.startsWith("save") || nome.startsWith("delete"));

        Long contrato = novoContrato();
        Long linha = jdbc.queryForObject("SELECT id FROM historico_contrato WHERE contrato_id = ?", Long.class,
                contrato);
        for (String sql : new String[] {"UPDATE historico_contrato SET descricao = 'x' WHERE id = ?",
                "DELETE FROM historico_contrato WHERE id = ?"}) {
            DataAccessException erro = catchThrowableOfType(DataAccessException.class, () -> jdbc.update(sql, linha));
            assertThat(tradutor.traduzir(erro)).isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                    e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.OPERACAO_NAO_PERMITIDA));
        }
    }

    @Test
    void contextoELimpoDentroDaMesmaTransacaoAposOServico() {
        Long contrato = novoContrato();

        transacao.executeWithoutResult(status -> {
            contratoService.alterarStatus(new AlterarStatusContratoCommand(contrato, StatusContrato.SUSPENSO,
                    "pausa"));
            assertThat(configuracao("app.motivo")).isNull();
            assertThat(configuracao("app.renovacao_id")).isNull();

            // Escrita posterior na mesma transacao nao herda o motivo.
            jdbc.update("UPDATE contrato SET data_fim = ? WHERE id = ?", DIA.plusYears(1), contrato);
        });

        var linhas = service.listarPorContrato(contrato, PageRequest.of(0, 10)).getContent();
        assertThat(linhas).hasSize(3);
        assertThat(linhas.get(1).motivo()).isEqualTo("pausa");
        assertThat(linhas.get(2).descricao()).isEqualTo("Alterado: data_fim");
        assertThat(linhas.get(2).motivo()).isNull();
        assertThat(linhas.get(2).renovacaoId()).isNull();
    }

    @Test
    void contextoELimpoQuandoAsAlteracoesFalham() {
        transacao.executeWithoutResult(status -> {
            RuntimeException falha = catchThrowableOfType(IllegalStateException.class,
                    () -> contexto.executar("motivo que vazaria", 123L, () -> {
                        throw new IllegalStateException("falha nas alteracoes");
                    }));
            assertThat(falha).hasMessage("falha nas alteracoes");
            assertThat(configuracao("app.motivo")).isNull();
            assertThat(configuracao("app.renovacao_id")).isNull();
            status.setRollbackOnly();
        });
    }

    @Test
    void contextoNaoSobreviveARollbackDeFalhaNoBanco() {
        Long contrato = novoContrato();

        // Falha do banco: a transacao e abortada e desfeita (nao da para limpar antes).
        assertThatThrownBy(() -> contratoService.atualizar(new AtualizarContratoCommand(contrato, DIA,
                DIA.minusDays(1), null, 10, null, "motivo da falha")))
                .isInstanceOf(ViolacaoIntegridadeException.class);

        // set_config(..., true) e local: nenhuma transacao seguinte o enxerga.
        transacao.executeWithoutResult(status -> {
            assertThat(configuracao("app.motivo")).isNull();
            assertThat(configuracao("app.renovacao_id")).isNull();
        });
        assertThat(service.listarPorContrato(contrato, PageRequest.of(0, 10)).getContent())
                .noneMatch(h -> "motivo da falha".equals(h.motivo()));
    }

    @Test
    void contextoExigeTransacaoEmAndamento() {
        assertThatThrownBy(() -> contexto.executar("m", null, () -> { }))
                .isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
    }
}
