package br.com.recurring_Genx.interfaces.rest.exception;

/** Erro de validacao de um campo do corpo ou de um parametro da requisicao. */
public record ErroCampo(String campo, String mensagem) {
}
