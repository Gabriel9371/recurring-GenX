package br.com.recurring_Genx.interfaces.rest.dto.request;

/**
 * Limites de tamanho e precisao aceitos pela API. Os de texto curto e os monetarios
 * espelham as colunas do banco ({@code VARCHAR(n)}, {@code NUMERIC(12,2)}); colunas
 * {@code TEXT} nao tem limite no banco e recebem aqui um teto de API.
 */
public final class LimitesCampos {

    /** Teto de API para colunas TEXT (observacoes, descricoes, motivos). */
    public static final int TEXTO_LONGO = 5000;

    /** NUMERIC(12,2): ate 10 digitos inteiros e 2 decimais. */
    public static final int DIGITOS_INTEIROS_MONETARIOS = 10;
    public static final int DIGITOS_DECIMAIS_MONETARIOS = 2;

    private LimitesCampos() {
    }
}
