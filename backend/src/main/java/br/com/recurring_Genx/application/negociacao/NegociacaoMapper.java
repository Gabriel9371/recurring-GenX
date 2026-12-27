package br.com.recurring_Genx.application.negociacao;

import br.com.recurring_Genx.domain.entity.Cliente;
import br.com.recurring_Genx.domain.entity.Negociacao;

/** Conversao explicita entre Commands/Results e {@link Negociacao}. Le o cliente: chame na transacao. */
final class NegociacaoMapper {

    private NegociacaoMapper() {
    }

    static Negociacao paraEntidade(CriarNegociacaoCommand command, Cliente cliente) {
        Negociacao negociacao = new Negociacao(cliente, command.titulo(), command.dataInicio());
        negociacao.setDescricao(command.descricao());
        return negociacao;
    }

    static void aplicar(AtualizarNegociacaoCommand command, Negociacao negociacao) {
        negociacao.setTitulo(command.titulo());
        negociacao.setDescricao(command.descricao());
        negociacao.setDataInicio(command.dataInicio());
    }

    static NegociacaoResult paraResult(Negociacao negociacao) {
        return new NegociacaoResult(
                negociacao.getId(),
                negociacao.getCliente().getId(),
                negociacao.getCliente().getNome(),
                negociacao.getTitulo(),
                negociacao.getDescricao(),
                negociacao.getDataInicio(),
                negociacao.getCriadoEm(),
                negociacao.getAtualizadoEm());
    }
}
