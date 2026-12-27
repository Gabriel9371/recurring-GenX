package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.negociacao.AtualizarNegociacaoCommand;
import br.com.recurring_Genx.application.negociacao.CriarNegociacaoCommand;
import br.com.recurring_Genx.application.negociacao.NegociacaoFiltro;
import br.com.recurring_Genx.application.negociacao.NegociacaoResult;
import br.com.recurring_Genx.interfaces.rest.dto.request.AtualizarNegociacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.CriarNegociacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.NegociacaoFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.NegociacaoResponse;

/** Conversao explicita entre os DTOs HTTP de negociacao e os Commands/Results. Sem regras. */
public final class NegociacaoRestMapper {

    private NegociacaoRestMapper() {
    }

    public static CriarNegociacaoCommand paraCriar(CriarNegociacaoRequest request) {
        return new CriarNegociacaoCommand(request.clienteId(), request.titulo(), request.descricao(),
                request.dataInicio());
    }

    public static AtualizarNegociacaoCommand paraAtualizar(Long id, AtualizarNegociacaoRequest request) {
        return new AtualizarNegociacaoCommand(id, request.titulo(), request.descricao(), request.dataInicio());
    }

    public static NegociacaoFiltro paraFiltro(NegociacaoFiltroRequest request) {
        return new NegociacaoFiltro(request.clienteId(), request.titulo());
    }

    public static NegociacaoResponse paraResponse(NegociacaoResult r) {
        return new NegociacaoResponse(r.id(), r.clienteId(), r.clienteNome(), r.titulo(), r.descricao(),
                r.dataInicio(), r.criadoEm(), r.atualizadoEm());
    }
}
