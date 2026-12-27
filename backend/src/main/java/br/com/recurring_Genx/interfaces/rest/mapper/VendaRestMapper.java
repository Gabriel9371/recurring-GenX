package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.venda.AtualizarObservacaoVendaCommand;
import br.com.recurring_Genx.application.venda.AtualizarVendaCommand;
import br.com.recurring_Genx.application.venda.CancelarVendaCommand;
import br.com.recurring_Genx.application.venda.CriarVendaCommand;
import br.com.recurring_Genx.application.venda.FecharVendaCommand;
import br.com.recurring_Genx.application.venda.VendaFechadaResult;
import br.com.recurring_Genx.application.venda.VendaFiltro;
import br.com.recurring_Genx.application.venda.VendaResult;
import br.com.recurring_Genx.interfaces.rest.dto.request.CancelamentoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.FecharVendaRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.ObservacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.VendaFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.VendaRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.VendaFechadaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.VendaResponse;

/** Conversao explicita entre os DTOs HTTP de venda e os Commands/Results. Sem regras. */
public final class VendaRestMapper {

    private VendaRestMapper() {
    }

    public static CriarVendaCommand paraCriar(VendaRequest r) {
        return new CriarVendaCommand(r.clienteId(), r.produtoId(), r.negociacaoId(), r.valorUnico(),
                r.valorAdesao(), r.valorMensalidade(), r.observacao());
    }

    public static AtualizarVendaCommand paraAtualizar(Long id, VendaRequest r) {
        return new AtualizarVendaCommand(id, r.clienteId(), r.produtoId(), r.negociacaoId(), r.valorUnico(),
                r.valorAdesao(), r.valorMensalidade(), r.observacao());
    }

    public static AtualizarObservacaoVendaCommand paraObservacao(Long id, ObservacaoRequest r) {
        return new AtualizarObservacaoVendaCommand(id, r.observacao());
    }

    public static FecharVendaCommand paraFechar(Long id, FecharVendaRequest r) {
        return new FecharVendaCommand(id, r.dataVenda(), r.dataFechamento());
    }

    public static CancelarVendaCommand paraCancelar(Long id, CancelamentoRequest r) {
        return new CancelarVendaCommand(id, r.dataCancelamento(), r.motivo());
    }

    public static VendaFiltro paraFiltro(VendaFiltroRequest r) {
        return new VendaFiltro(r.clienteId(), r.produtoId(), r.negociacaoId(), r.status(), r.dataVendaDe(),
                r.dataVendaAte());
    }

    public static VendaResponse paraResponse(VendaResult r) {
        return new VendaResponse(r.id(), r.clienteId(), r.clienteNome(), r.produtoId(), r.produtoNome(),
                r.negociacaoId(), r.status(), r.valorUnico(), r.valorAdesao(), r.valorMensalidade(), r.dataVenda(),
                r.dataFechamento(), r.dataCancelamento(), r.motivoCancelamento(), r.observacao(), r.criadoEm(),
                r.atualizadoEm());
    }

    public static VendaFechadaResponse paraResponse(VendaFechadaResult r) {
        return new VendaFechadaResponse(paraResponse(r.venda()),
                r.comissao() == null ? null : ComissaoRestMapper.paraResponse(r.comissao()));
    }
}
