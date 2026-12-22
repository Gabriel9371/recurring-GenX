package br.com.recurring_Genx.application.catalogo;

public record CategoriaResult(
        Long id,
        String nome,
        String descricao,
        boolean ativo) {
}
