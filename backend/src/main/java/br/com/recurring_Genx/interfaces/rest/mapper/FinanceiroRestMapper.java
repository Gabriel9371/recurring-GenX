package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.estorno.EstornoResult;
import br.com.recurring_Genx.application.estorno.RegistrarEstornoCommand;
import br.com.recurring_Genx.application.recebimento.RecebimentoResult;
import br.com.recurring_Genx.application.recebimento.RegistrarRecebimentoCommand;
import br.com.recurring_Genx.application.recebimento.SituacaoParcelaResult;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegistrarEstornoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegistrarRecebimentoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.EstornoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RecebimentoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.SituacaoParcelaResponse;

/** Conversao explicita entre os DTOs HTTP de recebimento/estorno e os Commands/Results. Sem regras. */
public final class FinanceiroRestMapper {

    private FinanceiroRestMapper() {
    }

    public static RegistrarRecebimentoCommand paraCommand(RegistrarRecebimentoRequest r) {
        return new RegistrarRecebimentoCommand(r.parcelaComissaoId(), r.valor(), r.dataRecebimento(),
                r.observacao());
    }

    public static RegistrarEstornoCommand paraCommand(RegistrarEstornoRequest r) {
        return new RegistrarEstornoCommand(r.recebimentoId(), r.valor(), r.dataEstorno(), r.motivo());
    }

    public static RecebimentoResponse paraResponse(RecebimentoResult r) {
        return new RecebimentoResponse(r.id(), r.parcelaComissaoId(), r.parcelaNumero(), r.comissaoId(), r.valor(),
                r.dataRecebimento(), r.observacao(), r.totalEstornado(), r.valorLiquido(), r.criadoEm());
    }

    public static SituacaoParcelaResponse paraResponse(SituacaoParcelaResult r) {
        return new SituacaoParcelaResponse(r.parcelaComissaoId(), r.comissaoId(), r.numero(), r.valorParcela(),
                r.totalRecebido(), r.totalEstornado(), r.valorRecebidoLiquido(), r.saldoRestante(), r.situacao());
    }

    public static EstornoResponse paraResponse(EstornoResult r) {
        return new EstornoResponse(r.id(), r.recebimentoId(), r.valor(), r.dataEstorno(), r.motivo(), r.criadoEm());
    }
}
