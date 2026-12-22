package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * Pagina de resultados com formato estavel (nao expoe a serializacao interna de
 * {@link Page}). {@code pagina} comeca em 0.
 */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {

    public static <R, T> PaginaResponse<T> de(Page<R> pagina, Function<R, T> conversao) {
        return new PaginaResponse<>(pagina.getContent().stream().map(conversao).toList(), pagina.getNumber(),
                pagina.getSize(), pagina.getTotalElements(), pagina.getTotalPages());
    }
}
