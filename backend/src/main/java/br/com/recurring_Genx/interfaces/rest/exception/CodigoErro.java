package br.com.recurring_Genx.interfaces.rest.exception;

/**
 * Valores da propriedade {@code codigo} das respostas de erro, estaveis para o
 * frontend. Violacoes de integridade usam o nome de
 * {@link br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade}.
 */
public final class CodigoErro {

    public static final String DADOS_INVALIDOS = "DADOS_INVALIDOS";
    public static final String REQUISICAO_INVALIDA = "REQUISICAO_INVALIDA";
    public static final String RECURSO_NAO_ENCONTRADO = "RECURSO_NAO_ENCONTRADO";
    public static final String REGRA_NEGOCIO = "REGRA_NEGOCIO";
    public static final String ERRO_INTERNO = "ERRO_INTERNO";

    private CodigoErro() {
    }
}
