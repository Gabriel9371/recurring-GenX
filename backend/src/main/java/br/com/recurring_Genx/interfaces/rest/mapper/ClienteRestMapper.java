package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.cliente.AtualizarClienteCommand;
import br.com.recurring_Genx.application.cliente.ClienteResult;
import br.com.recurring_Genx.application.cliente.CriarClienteCommand;
import br.com.recurring_Genx.interfaces.rest.dto.request.ClienteRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ClienteResponse;

/** Conversao explicita entre os DTOs HTTP de cliente e os Commands/Results. Sem regras. */
public final class ClienteRestMapper {

    private ClienteRestMapper() {
    }

    public static CriarClienteCommand paraCriar(ClienteRequest request) {
        return new CriarClienteCommand(request.tipoPessoa(), request.nome(), request.documento(), request.email(),
                request.telefone(), request.observacao());
    }

    public static AtualizarClienteCommand paraAtualizar(Long id, ClienteRequest request) {
        return new AtualizarClienteCommand(id, request.tipoPessoa(), request.nome(), request.documento(),
                request.email(), request.telefone(), request.observacao());
    }

    public static ClienteResponse paraResponse(ClienteResult r) {
        return new ClienteResponse(r.id(), r.tipoPessoa(), r.nome(), r.documento(), r.email(), r.telefone(),
                r.observacao(), r.ativo(), r.inativadoEm(), r.criadoEm(), r.atualizadoEm());
    }
}
