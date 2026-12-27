package br.com.recurring_Genx.application.renovacao;

import static br.com.recurring_Genx.TransacoesConcorrentes.TIMEOUT_SEGUNDOS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.TransacoesConcorrentes;
import br.com.recurring_Genx.TransacoesConcorrentes.Resultados;
import br.com.recurring_Genx.TransacoesConcorrentes.TransacaoAberta;
import br.com.recurring_Genx.application.contrato.ContratoService;
import br.com.recurring_Genx.application.contrato.CriarContratoCommand;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/** Renovacoes concorrentes do mesmo contrato, com transacoes e conexoes realmente distintas. */
class ConcorrenciaRenovacaoTest extends IntegracaoComercialTest {

    private static final LocalDate INICIO = LocalDate.parse("2026-01-01");

    @Autowired
    private RenovacaoService service;

    @Autowired
    private ContratoService contratoService;

    @Autowired
    private TradutorErroPostgres tradutor;

    @Autowired
    private TransactionTemplate transacao;

    private TransacoesConcorrentes concorrentes;
    private final AtomicInteger ano = new AtomicInteger(2027);

    @BeforeEach
    void iniciarThreads() {
        concorrentes = new TransacoesConcorrentes(transacao);
    }

    @AfterEach
    void encerrarThreads() {
        concorrentes.close();
    }

    private Long novoContrato() {
        Long venda = vendaFechadaSemComissao(novoCliente(), novoProduto("RECORRENTE"), null, null, "100.00",
                LocalDate.parse("2025-12-15"));
        return contratoService.criar(new CriarContratoCommand(venda, INICIO, LocalDate.parse("2026-12-31"),
                new BigDecimal("100.00"), 10, null, null)).id();
    }

    private RenovacaoResult renovar(Long contrato) {
        int a = ano.getAndIncrement();
        return service.registrar(new RegistrarRenovacaoCommand(contrato, LocalDate.of(a - 1, 12, 20),
                LocalDate.of(a, 1, 1), LocalDate.of(a, 12, 31), null, null, null));
    }

    @Test
    void segundaRenovacaoEsperaOLockDoContratoERecebeOProximoNumero() throws Exception {
        Long contrato = novoContrato();

        TransacaoAberta primeira = concorrentes.abrirTransacaoCom(() -> renovar(contrato));
        Future<RenovacaoResult> segunda = concorrentes.submeter(() -> renovar(contrato));

        aguardarTransacoesBloqueadas(1);
        assertThat(segunda).isNotDone();

        primeira.confirmar();
        assertThat(segunda.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS).numero()).isEqualTo(2);
        assertThat(service.listarPorContrato(contrato)).extracting(RenovacaoResult::numero).containsExactly(1, 2);
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM historico_contrato WHERE contrato_id = ? AND renovacao_id IS NOT NULL",
                Integer.class, contrato)).isEqualTo(2);
    }

    @Test
    void renovacoesDisparadasAoMesmoTempoRecebemNumerosUnicosESequenciais() throws Exception {
        Long contrato = novoContrato();

        Resultados resultados = concorrentes.disparar(5, () -> renovar(contrato));

        assertThat(resultados.sucessos()).isEqualTo(5);
        assertThat(service.listarPorContrato(contrato)).extracting(RenovacaoResult::numero)
                .containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void bancoRecusaNumeroRepetidoMesmoSemOService() throws Exception {
        Long contrato = novoContrato();
        String insert = """
                INSERT INTO renovacao (contrato_id, numero, data_renovacao, periodo_inicio) VALUES (?, 1, ?, ?)
                """;

        TransacaoAberta primeira = concorrentes.abrirTransacaoCom(() -> jdbc.update(insert, contrato, INICIO, INICIO));
        Future<?> segunda = concorrentes.submeterEmTransacao(() -> jdbc.update(insert, contrato, INICIO, INICIO));

        // A segunda espera o indice unico ate a primeira terminar.
        aguardarTransacoesBloqueadas(1);
        primeira.confirmar();

        ExecutionException erro = catchThrowableOfType(ExecutionException.class,
                () -> segunda.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertThat(erro).isNotNull();
        assertThat(tradutor.traduzir((DataAccessException) erro.getCause()))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getRestricao()).isEqualTo("uk_renovacao_numero"));
        assertThat(service.listarPorContrato(contrato)).hasSize(1);
    }
}
