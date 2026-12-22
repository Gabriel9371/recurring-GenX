package br.com.recurring_Genx.application.exception;

/**
 * Erro de negocio causado por uma violacao de integridade recusada pelo banco.
 *
 * <p>A mensagem e segura para o usuario final: nunca contem SQL nem o texto do
 * PostgreSQL. A excecao original fica preservada como causa, e o nome da
 * restricao violada (quando o banco o informa) fica disponivel para logs e
 * para a futura camada de API.
 */
public class ViolacaoIntegridadeException extends RuntimeException {

    private final TipoViolacaoIntegridade tipo;
    private final String restricao;

    public ViolacaoIntegridadeException(TipoViolacaoIntegridade tipo, String restricao, String mensagem,
            Throwable causa) {
        super(mensagem, causa);
        this.tipo = tipo;
        this.restricao = restricao;
    }

    public TipoViolacaoIntegridade getTipo() {
        return tipo;
    }

    /** Nome da constraint violada, ou {@code null} quando a recusa veio de um trigger. */
    public String getRestricao() {
        return restricao;
    }
}
