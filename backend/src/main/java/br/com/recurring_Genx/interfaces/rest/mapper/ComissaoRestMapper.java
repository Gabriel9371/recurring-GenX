package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.comissao.CancelarComissaoCommand;
import br.com.recurring_Genx.application.comissao.ComissaoMensalResult;
import br.com.recurring_Genx.application.comissao.ComissaoResult;
import br.com.recurring_Genx.application.comissao.ParcelaComissaoResult;
import br.com.recurring_Genx.application.comissao.RegraAplicadaResult;
import br.com.recurring_Genx.interfaces.rest.dto.request.CancelamentoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ComissaoMensalResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ParcelaComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RegraAplicadaResponse;

/** Conversao explicita entre os DTOs HTTP de comissao e os Commands/Results. Sem regras. */
public final class ComissaoRestMapper {

    private ComissaoRestMapper() {
    }

    public static CancelarComissaoCommand paraCancelar(Long id, CancelamentoRequest r) {
        return new CancelarComissaoCommand(id, r.dataCancelamento(), r.motivo());
    }

    public static ComissaoResponse paraResponse(ComissaoResult r) {
        return new ComissaoResponse(r.id(), r.vendaId(), paraResponse(r.regraAplicada()), r.valorBase(),
                r.valorTotal(), r.status(), r.dataCancelamento(), r.motivoCancelamento(),
                r.parcelas().stream().map(ComissaoRestMapper::paraResponse).toList(), r.criadoEm(),
                r.atualizadoEm());
    }

    public static ComissaoMensalResponse paraResponse(ComissaoMensalResult r) {
        return new ComissaoMensalResponse(r.comissaoId(), r.parcelaId(), r.dataPrevista(), r.valorBase(), r.valor(),
                r.valorRecebido(), r.status());
    }

    public static ParcelaComissaoResponse paraResponse(ParcelaComissaoResult r) {
        return new ParcelaComissaoResponse(r.id(), r.numero(), r.valor(), r.dataPrevistaPagamento());
    }

    private static RegraAplicadaResponse paraResponse(RegraAplicadaResult r) {
        return new RegraAplicadaResponse(r.regraComissaoId(), r.nome(), r.baseCalculo(), r.tipoCalculo(),
                r.percentual(), r.valorFixo(), r.quantidadeParcelas());
    }
}
