package br.com.recurring_Genx.application.contrato;

import br.com.recurring_Genx.domain.entity.Contrato;
import br.com.recurring_Genx.domain.entity.HistoricoContrato;
import br.com.recurring_Genx.domain.entity.Renovacao;
import br.com.recurring_Genx.domain.entity.Venda;

/**
 * Conversao explicita entre Commands/Results e {@link Contrato}/{@link HistoricoContrato}.
 * Sem regras de negocio. O dia de vencimento chega ja convertido pelo service.
 * {@link #paraResult(Contrato)} le venda, cliente e produto: chame na transacao.
 */
final class ContratoMapper {

    private ContratoMapper() {
    }

    static Contrato paraEntidade(CriarContratoCommand command, Short diaVencimento, Venda venda) {
        Contrato contrato = new Contrato(venda);
        contrato.setDataInicio(command.dataInicio());
        contrato.setDataFim(command.dataFim());
        contrato.setValorMensalidade(command.valorMensalidade());
        contrato.setDiaVencimento(diaVencimento);
        contrato.setObservacao(command.observacao());
        return contrato;
    }

    static void aplicar(AtualizarContratoCommand command, Short diaVencimento, Contrato contrato) {
        contrato.setDataInicio(command.dataInicio());
        contrato.setDataFim(command.dataFim());
        contrato.setValorMensalidade(command.valorMensalidade());
        contrato.setDiaVencimento(diaVencimento);
        contrato.setObservacao(command.observacao());
    }

    static ContratoResult paraResult(Contrato contrato) {
        Venda venda = contrato.getVenda();
        return new ContratoResult(
                contrato.getId(),
                venda.getId(),
                venda.getCliente().getId(),
                venda.getCliente().getNome(),
                venda.getProduto().getId(),
                venda.getProduto().getNome(),
                contrato.getStatus(),
                contrato.getDataInicio(),
                contrato.getDataFim(),
                contrato.getValorMensalidade(),
                paraInteiro(contrato.getDiaVencimento()),
                contrato.getObservacao(),
                contrato.getCriadoEm(),
                contrato.getAtualizadoEm());
    }

    /** Contrato e renovacao lidos so pelo id (proxy LAZY, sem consulta). */
    static HistoricoContratoResult paraResult(HistoricoContrato historico) {
        Renovacao renovacao = historico.getRenovacao();
        return new HistoricoContratoResult(
                historico.getId(),
                historico.getContrato().getId(),
                renovacao != null ? renovacao.getId() : null,
                historico.getDescricao(),
                historico.getMotivo(),
                historico.getOcorridoEm(),
                historico.getStatusAnterior(),
                historico.getStatusNovo(),
                historico.getValorMensalidadeAnterior(),
                historico.getValorMensalidadeNovo(),
                paraInteiro(historico.getDiaVencimentoAnterior()),
                paraInteiro(historico.getDiaVencimentoNovo()),
                historico.getDataInicioAnterior(),
                historico.getDataInicioNovo(),
                historico.getDataFimAnterior(),
                historico.getDataFimNovo());
    }

    private static Integer paraInteiro(Short valor) {
        return valor == null ? null : valor.intValue();
    }
}
