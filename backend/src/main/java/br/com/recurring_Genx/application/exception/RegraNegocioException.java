package br.com.recurring_Genx.application.exception;

import java.util.function.Supplier;

/**
 * Operacao recusada por uma regra de negocio, detectada na aplicacao (no service
 * ou nos metodos de dominio das entidades) antes de chegar ao banco.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }

    public RegraNegocioException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    /**
     * Executa um metodo de dominio de entidade e converte as recusas dele
     * ({@link IllegalStateException}, {@link IllegalArgumentException}) nesta excecao,
     * preservando mensagem e causa. Use apenas em volta da chamada ao metodo de dominio.
     */
    public static void executar(Runnable operacaoDeDominio) {
        executar(() -> {
            operacaoDeDominio.run();
            return null;
        });
    }

    /** Como {@link #executar(Runnable)}, para construtores e metodos de dominio que devolvem valor. */
    public static <T> T executar(Supplier<T> operacaoDeDominio) {
        try {
            return operacaoDeDominio.get();
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new RegraNegocioException(e.getMessage(), e);
        }
    }
}
