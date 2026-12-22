package br.com.recurring_Genx.application.venda;

import br.com.recurring_Genx.domain.entity.Cliente;
import br.com.recurring_Genx.domain.entity.Negociacao;
import br.com.recurring_Genx.domain.entity.Produto;
import br.com.recurring_Genx.domain.entity.Venda;

/**
 * Conversao explicita entre Commands/Results e a entidade {@link Venda}. Sem regras
 * de negocio: os setters da entidade aplicam as dela (dados comerciais so em
 * EM_NEGOCIACAO). Publico porque a negociacao tambem devolve vendas.
 *
 * <p>{@link #paraResult} le cliente e produto: chame dentro da transacao, com eles
 * carregados.
 */
public final class VendaMapper {

    private VendaMapper() {
    }

    static Venda paraEntidade(CriarVendaCommand command, Cliente cliente, Produto produto, Negociacao negociacao) {
        Venda venda = new Venda(cliente, produto);
        venda.setNegociacao(negociacao);
        venda.setValorUnico(command.valorUnico());
        venda.setValorAdesao(command.valorAdesao());
        venda.setValorMensalidade(command.valorMensalidade());
        venda.setObservacao(command.observacao());
        return venda;
    }

    static void aplicar(AtualizarVendaCommand command, Cliente cliente, Produto produto, Negociacao negociacao,
            Venda venda) {
        venda.setCliente(cliente);
        venda.setProduto(produto);
        venda.setNegociacao(negociacao);
        venda.setValorUnico(command.valorUnico());
        venda.setValorAdesao(command.valorAdesao());
        venda.setValorMensalidade(command.valorMensalidade());
        venda.setObservacao(command.observacao());
    }

    public static VendaResult paraResult(Venda venda) {
        Negociacao negociacao = venda.getNegociacao();
        return new VendaResult(
                venda.getId(),
                venda.getCliente().getId(),
                venda.getCliente().getNome(),
                venda.getProduto().getId(),
                venda.getProduto().getNome(),
                negociacao != null ? negociacao.getId() : null,
                venda.getStatus(),
                venda.getValorUnico(),
                venda.getValorAdesao(),
                venda.getValorMensalidade(),
                venda.getDataVenda(),
                venda.getDataFechamento(),
                venda.getDataCancelamento(),
                venda.getMotivoCancelamento(),
                venda.getObservacao(),
                venda.getCriadoEm(),
                venda.getAtualizadoEm());
    }
}
