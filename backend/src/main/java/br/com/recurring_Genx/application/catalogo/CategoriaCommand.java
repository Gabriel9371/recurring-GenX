package br.com.recurring_Genx.application.catalogo;

/** Dados de uma categoria, na criacao e na atualizacao (substituicao completa). */
public record CategoriaCommand(
        String nome,
        String descricao) {
}
