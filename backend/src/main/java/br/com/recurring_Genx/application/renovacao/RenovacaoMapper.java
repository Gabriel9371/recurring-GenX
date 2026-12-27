package br.com.recurring_Genx.application.renovacao;

import br.com.recurring_Genx.domain.entity.Renovacao;

/** Conversao explicita de {@link Renovacao} em Result. O contrato e lido so pelo id (sem consulta). */
final class RenovacaoMapper {

    private RenovacaoMapper() {
    }

    static RenovacaoResult paraResult(Renovacao renovacao) {
        return new RenovacaoResult(
                renovacao.getId(),
                renovacao.getContrato().getId(),
                renovacao.getNumero(),
                renovacao.getDataRenovacao(),
                renovacao.getPeriodoInicio(),
                renovacao.getPeriodoFim(),
                renovacao.getValorMensalidadeAnterior(),
                renovacao.getValorMensalidadeNovo(),
                renovacao.getObservacao(),
                renovacao.getCriadoEm());
    }
}
