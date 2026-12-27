package br.com.recurring_Genx.interfaces.rest.controller;

import java.net.URI;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** URI do cabecalho {@code Location} de um recurso criado. */
final class Localizacao {

    private Localizacao() {
    }

    static URI de(String caminho, Object id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(caminho).buildAndExpand(id).toUri();
    }
}
