package br.com.recurring_Genx.interfaces.rest.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Paginacao das listagens: parametros {@code pagina} (a partir de 0) e {@code tamanho}
 * (1 a {@value #TAMANHO_MAXIMO}), validados nos controllers. A ordenacao nao e
 * escolhida pelo cliente: cada service aplica a sua ordem padrao.
 */
final class Paginacao {

    static final String PAGINA_PADRAO = "0";
    static final String TAMANHO_PADRAO = "20";
    static final int TAMANHO_MAXIMO = 100;

    private Paginacao() {
    }

    static Pageable de(int pagina, int tamanho) {
        return PageRequest.of(pagina, tamanho);
    }
}
