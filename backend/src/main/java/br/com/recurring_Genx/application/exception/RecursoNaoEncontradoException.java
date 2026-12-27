package br.com.recurring_Genx.application.exception;

/** Registro solicitado por um caso de uso nao existe. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String recurso, Object identificador) {
        super("Registro não encontrado: " + recurso + " " + identificador);
    }
}
