package br.com.recurring_Genx.interfaces.rest.dto.response;


public record CategoriaResponse(
        Long id,
        String nome,
        String descricao,
        boolean ativo) {
}
