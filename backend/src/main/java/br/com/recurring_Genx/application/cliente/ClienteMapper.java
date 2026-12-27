package br.com.recurring_Genx.application.cliente;

import br.com.recurring_Genx.domain.entity.Cliente;

/** Conversao explicita entre Commands/Results e a entidade {@link Cliente}. Sem regras de negocio. */
final class ClienteMapper {

    private ClienteMapper() {
    }

    static Cliente paraEntidade(CriarClienteCommand command) {
        Cliente cliente = new Cliente(command.tipoPessoa(), command.nome());
        cliente.setDocumento(command.documento());
        cliente.setEmail(command.email());
        cliente.setTelefone(command.telefone());
        cliente.setObservacao(command.observacao());
        return cliente;
    }

    static void aplicar(AtualizarClienteCommand command, Cliente cliente) {
        cliente.setTipoPessoa(command.tipoPessoa());
        cliente.setNome(command.nome());
        cliente.setDocumento(command.documento());
        cliente.setEmail(command.email());
        cliente.setTelefone(command.telefone());
        cliente.setObservacao(command.observacao());
    }

    static ClienteResult paraResult(Cliente cliente) {
        return new ClienteResult(
                cliente.getId(),
                cliente.getTipoPessoa(),
                cliente.getNome(),
                cliente.getDocumento(),
                cliente.getEmail(),
                cliente.getTelefone(),
                cliente.getObservacao(),
                cliente.isAtivo(),
                cliente.getInativadoEm(),
                cliente.getCriadoEm(),
                cliente.getAtualizadoEm());
    }
}
