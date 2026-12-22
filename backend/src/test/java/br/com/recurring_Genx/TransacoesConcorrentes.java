package br.com.recurring_Genx;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.transaction.support.TransactionTemplate;

import br.com.recurring_Genx.application.exception.RegraNegocioException;

/**
 * Apoio aos testes de concorrencia: cada operacao roda na propria thread, portanto
 * com a propria conexao e transacao. Feche ao final do teste.
 */
public final class TransacoesConcorrentes implements AutoCloseable {

    public static final long TIMEOUT_SEGUNDOS = 15;

    private final ExecutorService executor = Executors.newFixedThreadPool(8);
    private final TransactionTemplate transacao;

    public TransacoesConcorrentes(TransactionTemplate transacao) {
        this.transacao = transacao;
    }

    /** Transacao em outra thread, ja com a operacao executada e o commit pendente. */
    public record TransacaoAberta(Future<?> fim, CountDownLatch liberar) {

        /** Libera o commit e espera a transacao terminar (propaga falhas). */
        public void confirmar() throws Exception {
            liberar.countDown();
            fim.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        }
    }

    public record Resultados(int sucessos, int recusas) {
    }

    /** Executa a operacao numa transacao de outra thread e a mantem aberta (com seus locks). */
    public TransacaoAberta abrirTransacaoCom(Runnable operacao) throws Exception {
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

    /** Executa em outra thread (a operacao define a propria transacao). */
    public <T> Future<T> submeter(Callable<T> operacao) {
        return executor.submit(operacao);
    }

    public Future<?> submeter(Runnable operacao) {
        return executor.submit(operacao);
    }

    /** Executa em outra thread, dentro de uma transacao propria. */
    public Future<?> submeterEmTransacao(Runnable operacao) {
        return executor.submit(() -> transacao.executeWithoutResult(status -> operacao.run()));
    }

    /**
     * Dispara {@code quantidade} operacoes iguais ao mesmo tempo, cada uma na propria
     * transacao. {@link RegraNegocioException} conta como recusa; qualquer outra falha
     * e propagada.
     */
    public Resultados disparar(int quantidade, Runnable operacao) throws Exception {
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
            futuro.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        }
        return new Resultados(sucessos.get(), recusas.get());
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }

    private static void aguardar(CountDownLatch latch) {
        try {
            if (!latch.await(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Tempo esgotado aguardando sinal do teste");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
