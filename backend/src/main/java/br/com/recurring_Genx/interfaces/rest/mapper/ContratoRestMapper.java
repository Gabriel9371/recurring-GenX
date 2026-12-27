package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.comissao.RecorrenciaResult;
import br.com.recurring_Genx.application.contrato.AlterarStatusContratoCommand;
import br.com.recurring_Genx.application.contrato.AtualizarContratoCommand;
import br.com.recurring_Genx.application.contrato.ContratoFiltro;
import br.com.recurring_Genx.application.contrato.ContratoResult;
import br.com.recurring_Genx.application.contrato.CriarContratoCommand;
import br.com.recurring_Genx.application.contrato.HistoricoContratoResult;
import br.com.recurring_Genx.application.renovacao.RegistrarRenovacaoCommand;
import br.com.recurring_Genx.application.renovacao.RenovacaoResult;
import br.com.recurring_Genx.interfaces.rest.dto.request.AlterarStatusContratoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.AtualizarContratoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.ContratoFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.CriarContratoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegistrarRenovacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ContratoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.HistoricoContratoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RecorrenciaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RenovacaoResponse;

/** Conversao explicita entre os DTOs HTTP de contrato/renovacao/historico e os Commands/Results. */
public final class ContratoRestMapper {

    private ContratoRestMapper() {
    }

    public static CriarContratoCommand paraCriar(CriarContratoRequest r) {
        return new CriarContratoCommand(r.vendaId(), r.dataInicio(), r.dataFim(), r.valorMensalidade(),
                r.diaVencimento(), r.observacao(), r.motivo());
    }

    public static AtualizarContratoCommand paraAtualizar(Long id, AtualizarContratoRequest r) {
        return new AtualizarContratoCommand(id, r.dataInicio(), r.dataFim(), r.valorMensalidade(),
                r.diaVencimento(), r.observacao(), r.motivo());
    }

    public static AlterarStatusContratoCommand paraAlterarStatus(Long id, AlterarStatusContratoRequest r) {
        return new AlterarStatusContratoCommand(id, r.status(), r.motivo());
    }

    public static RecorrenciaResponse paraResponse(RecorrenciaResult r) {
        return new RecorrenciaResponse(r.contratosAtivos(), r.mensalidades(), r.comissaoMensal());
    }

    public static ContratoFiltro paraFiltro(ContratoFiltroRequest r) {
        return new ContratoFiltro(r.clienteId(), r.status(), r.dataFimAte());
    }

    public static RegistrarRenovacaoCommand paraRenovacao(RegistrarRenovacaoRequest r) {
        return new RegistrarRenovacaoCommand(r.contratoId(), r.dataRenovacao(), r.periodoInicio(), r.periodoFim(),
                r.valorMensalidadeNovo(), r.observacao(), r.motivo());
    }

    public static ContratoResponse paraResponse(ContratoResult r) {
        return new ContratoResponse(r.id(), r.vendaId(), r.clienteId(), r.clienteNome(), r.produtoId(),
                r.produtoNome(), r.status(), r.dataInicio(), r.dataFim(), r.valorMensalidade(), r.diaVencimento(),
                r.observacao(), r.criadoEm(), r.atualizadoEm());
    }

    public static HistoricoContratoResponse paraResponse(HistoricoContratoResult r) {
        return new HistoricoContratoResponse(r.id(), r.contratoId(), r.renovacaoId(), r.descricao(), r.motivo(),
                r.ocorridoEm(), r.statusAnterior(), r.statusNovo(), r.valorMensalidadeAnterior(),
                r.valorMensalidadeNovo(), r.diaVencimentoAnterior(), r.diaVencimentoNovo(), r.dataInicioAnterior(),
                r.dataInicioNovo(), r.dataFimAnterior(), r.dataFimNovo());
    }

    public static RenovacaoResponse paraResponse(RenovacaoResult r) {
        return new RenovacaoResponse(r.id(), r.contratoId(), r.numero(), r.dataRenovacao(), r.periodoInicio(),
                r.periodoFim(), r.valorMensalidadeAnterior(), r.valorMensalidadeNovo(), r.observacao(),
                r.criadoEm());
    }
}
