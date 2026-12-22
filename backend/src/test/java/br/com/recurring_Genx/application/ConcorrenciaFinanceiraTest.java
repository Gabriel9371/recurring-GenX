package br.com.recurring_Genx.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.recurring_Genx.IntegracaoComercialTest;
import br.com.recurring_Genx.application.comissao.CancelarComissaoCommand;
import br.com.recurring_Genx.application.comissao.ComissaoResult;
import br.com.recurring_Genx.application.comissao.ComissaoService;
import br.com.recurring_Genx.application.estorno.EstornoService;
import br.com.recurring_Genx.application.estorno.RegistrarEstornoCommand;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.application.recebimento.RecebimentoService;
import br.com.recurring_Genx.application.recebimento.RegistrarRecebimentoCommand;
import br.com.recurring_Genx.infrastructure.persistence.TradutorErroPostgres;

/**
 * Concorrencia real: cada operacao roda na propria thread, com a propria conexao e
 * transacao, contra o PostgreSQL. Nos cenarios deterministicos, uma transacao fica
 * aberta segurando o lock e o teste confirma, por {@code pg_stat_activity}, que a
 * outra esta parada esperando por ele antes de liberar a primeira.
 */
class ConcorrenciaFinanceiraTest extends IntegracaoComercialTest {

    private static final LocalDate DIA = LocalDate.parse("2026-04-05");
    private static final long TIMEOUT = 15;

    @Autowired
    private RecebimentoService recebimentoService;

    @Autowired
    private EstornoService estornoService;

    @Autowired
    private ComissaoService comissaoService;

    @Autowired
    private TradutorErroPostgres tradutor;

    @Autowired
    private TransactionTemplate transacao;

    private final ExecutorService executor = Executors.newFixedThreadPool(8);

    @AfterEach
    void encerrarThreads() {
        executor.shutdownNow();
    }

    // ---------------------------------------------------------------- recebimentos

    @Test
    void recebimentoEsperaOLockDaParcelaENaoConsomeSaldoJaUsado() throws Exception {
        Long parcela = parcelaDeCem();

        TransacaoAberta primeira = abrirTransacaoCom(() -> receber(parcela, "60.00"));
        Future<?> segunda = executor.submit(() -> receber(parcela, "60.00"));

        aguardarTransacoesBloqueadas(1);
        assertThat(segunda).isNotDone();

        primeira.confirmar();
        assertThatThrownBy(() -> segunda.get(TIMEOUT, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(RegraNegocioException.class);
        assertThat(totalRecebido(parcela)).isEqualByComparingTo("60.00");
    }

    @Test
    void recebimentosDisparadosAoMesmoTempoNuncaUltrapassamAParcela() throws Exception {
        Long parcela = parcelaDeCem();

        Resultados resultados = disparar(5, () -> receber(parcela, "30.00"));

        assertThat(resultados.sucessos()).isEqualTo(3);
        assertThat(resultados.recusas()).isEqualTo(2);
        assertThat(totalRecebido(parcela)).isEqualByComparingTo("90.00");
    }

    @Test
    void bancoSerializaRecebimentosMesmoSemOService() throws Exception {
        Long parcela = parcelaDeCem();
        String insert = "INSERT INTO recebimento (parcela_comissao_id, valor, data_recebimento) VALUES (?, 60, ?)";

        TransacaoAberta primeira = abrirTransacaoCom(() -> jdbc.update(insert, parcela, DIA));
        Future<?> segunda = executor.submit(() -> transacao.executeWithoutResult(s -> jdbc.update(insert, parcela, DIA)));

        aguardarTransacoesBloqueadas(1);
        primeira.confirmar();

        assertRecusadoPeloBanco(segunda);
        assertThat(totalRecebido(parcela)).isEqualByComparingTo("60.00");
    }

    @Test
    void cancelamentoDaComissaoEsperaRecebimentoEmAndamentoESemDeadlock() throws Exception {
        ComissaoResult comissao = comissaoFechada("1000.00", "10", 1);
        Long parcela = comissao.parcelas().get(0).id();

        TransacaoAberta recebimento = abrirTransacaoCom(() -> receber(parcela, "30.00"));
        Future<?> cancelamento = executor.submit(() -> comissaoService.cancelar(
                new CancelarComissaoCommand(comissao.id(), DIA, "venda desfeita")));

        aguardarTransacoesBloqueadas(1);
        recebimento.confirmar();

        // O cancelamento so prossegue depois do commit e entao enxerga o valor recebido.
        assertThatThrownBy(() -> cancelamento.get(TIMEOUT, TimeUnit.SECONDS))
                .cause().isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO));
        assertThat(jdbc.queryForObject("SELECT status FROM comissao WHERE id = ?", String.class, comissao.id()))
                .isEqualTo("ATIVA");
    }

    // ---------------------------------------------------------------- estornos

    @Test
    void estornoEsperaOLockDoRecebimentoENaoConsomeSaldoJaEstornado() throws Exception {
        Long recebimento = recebimentoDeCem();

        TransacaoAberta primeiro = abrirTransacaoCom(() -> estornar(recebimento, "60.00"));
        Future<?> segundo = executor.submit(() -> estornar(recebimento, "60.00"));

        aguardarTransacoesBloqueadas(1);
        assertThat(segundo).isNotDone();

        primeiro.confirmar();
        assertThatThrownBy(() -> segundo.get(TIMEOUT, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(RegraNegocioException.class);
        assertThat(totalEstornado(recebimento)).isEqualByComparingTo("60.00");
    }

    @Test
    void estornosDisparadosAoMesmoTempoNuncaUltrapassamORecebimento() throws Exception {
        Long recebimento = recebimentoDeCem();

        Resultados resultados = disparar(5, () -> estornar(recebimento, "30.00"));

        assertThat(resultados.sucessos()).isEqualTo(3);
        assertThat(resultados.recusas()).isEqualTo(2);
        assertThat(totalEstornado(recebimento)).isEqualByComparingTo("90.00");
    }

    @Test
    void bancoSerializaEstornosMesmoSemOService() throws Exception {
        Long recebimento = recebimentoDeCem();
        String insert = """
                INSERT INTO estorno_recebimento (recebimento_id, valor, data_estorno, motivo) VALUES (?, 60, ?, 'x')
                """;

        TransacaoAberta primeiro = abrirTransacaoCom(() -> jdbc.update(insert, recebimento, DIA));
        Future<?> segundo = executor.submit(
                () -> transacao.executeWithoutResult(s -> jdbc.update(insert, recebimento, DIA)));

        aguardarTransacoesBloqueadas(1);
        primeiro.confirmar();

        assertRecusadoPeloBanco(segundo);
        assertThat(totalEstornado(recebimento)).isEqualByComparingTo("60.00");
    }

    // ---------------------------------------------------------------- apoio

    private Long parcelaDeCem() {
        return comissaoFechada("1000.00", "10", 1).parcelas().get(0).id();
    }

    private Long recebimentoDeCem() {
        return receber(parcelaDeCem(), "100.00");
    }

    private Long receber(Long parcela, String valor) {
        return recebimentoService.registrar(
                new RegistrarRecebimentoCommand(parcela, new BigDecimal(valor), DIA, null)).id();
    }

    private void estornar(Long recebimento, String valor) {
        estornoService.registrar(new RegistrarEstornoCommand(recebimento, new BigDecimal(valor), DIA, "motivo"));
    }

    private BigDecimal totalRecebido(Long parcela) {
        return jdbc.queryForObject("SELECT coalesce(sum(valor), 0) FROM recebimento WHERE parcela_comissao_id = ?",
                BigDecimal.class, parcela);
    }

    private BigDecimal totalEstornado(Long recebimento) {
        return jdbc.queryForObject("SELECT coalesce(sum(valor), 0) FROM estorno_recebimento WHERE recebimento_id = ?",
                BigDecimal.class, recebimento);
    }

    private void assertRecusadoPeloBanco(Future<?> operacao) {
        ExecutionException erro = catchThrowableOfType(ExecutionException.class,
                () -> operacao.get(TIMEOUT, TimeUnit.SECONDS));
        assertThat(erro).as("a segunda transacao deveria ser recusada").isNotNull();
        assertThat(erro.getCause()).isInstanceOf(DataAccessException.class);
        assertThat(tradutor.traduzir((DataAccessException) erro.getCause()))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO));
    }

    /** Transacao em outra thread, ja com a operacao executada e o commit pendente. */
    private record TransacaoAberta(Future<?> fim, CountDownLatch liberar) {

        void confirmar() throws Exception {
            liberar.countDown();
            fim.get(TIMEOUT, TimeUnit.SECONDS);
        }
    }

    private TransacaoAberta abrirTransacaoCom(Runnable operacao) throws Exception {
        CountDownLatch executada = new CountDownLatch(1);
        CountDownLatch liberar = new CountDownLatch(1);
        Future<?> fim = executor.submit(() -> transacao.executeWithoutResult(status -> {
            operacao.run();
            executada.countDown();
            aguardar(liberar);
        }));
        while (!executada.await(50, TimeUnit.MILLISECONDS)) {
            if (fim.isDone()) {
                fim.get(); // propaga a falha da operacao
                throw new AssertionError("A transacao terminou antes de sinalizar");
            }
        }
        return new TransacaoAberta(fim, liberar);
    }

    private record Resultados(int sucessos, int recusas) {
    }

    /** Dispara {@code quantidade} operacoes iguais ao mesmo tempo, cada uma na propria transacao. */
    private Resultados disparar(int quantidade, Runnable operacao) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        AtomicInteger sucessos = new AtomicInteger();
        AtomicInteger recusas = new AtomicInteger();
        List<Future<?>> futuros = new ArrayList<>();
        for (int i = 0; i < quantidade; i++) {
            Callable<Void> tarefa = () -> {
                aguardar(largada);
                try {
                    operacao.run();
                    sucessos.incrementAndGet();
                } catch (RegraNegocioException e) {
                    recusas.incrementAndGet();
                }
                return null;
            };
            futuros.add(executor.submit(tarefa));
        }
        largada.countDown();
        for (Future<?> futuro : futuros) {
            futuro.get(TIMEOUT, TimeUnit.SECONDS); // falha inesperada propaga aqui
        }
        return new Resultados(sucessos.get(), recusas.get());
    }

    private static void aguardar(CountDownLatch latch) {
        try {
            if (!latch.await(TIMEOUT, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Tempo esgotado aguardando sinal do teste");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
