package br.com.recurring_Genx.application.estorno;

import br.com.recurring_Genx.domain.entity.Estorno;

/** Conversao explicita de {@link Estorno} em Result. O recebimento e lido so pelo id (sem consulta). */
final class EstornoMapper {

    private EstornoMapper() {
    }

    static EstornoResult paraResult(Estorno estorno) {
        return new EstornoResult(
                estorno.getId(),
                estorno.getRecebimento().getId(),
                estorno.getValor(),
                estorno.getDataEstorno(),
                estorno.getMotivo(),
                estorno.getCriadoEm());
    }
}
