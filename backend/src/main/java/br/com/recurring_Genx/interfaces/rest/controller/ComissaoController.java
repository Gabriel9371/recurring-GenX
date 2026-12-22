package br.com.recurring_Genx.interfaces.rest.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.comissao.ComissaoService;
import br.com.recurring_Genx.application.recebimento.RecebimentoService;
import br.com.recurring_Genx.interfaces.rest.dto.request.CancelamentoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ParcelaComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RecebimentoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.SituacaoParcelaResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.ComissaoRestMapper;
import br.com.recurring_Genx.interfaces.rest.mapper.FinanceiroRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Comissoes e parcelas. A comissao e gerada pelo fechamento da venda
 * ({@code POST /api/v1/vendas/{id}/fechar}); aqui ha consulta e cancelamento.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Comissoes")
public class ComissaoController {

    private final ComissaoService service;
    private final RecebimentoService recebimentoService;

    public ComissaoController(ComissaoService service, RecebimentoService recebimentoService) {
        this.service = service;
        this.recebimentoService = recebimentoService;
    }

    @GetMapping("/comissoes/{id}")
    public ComissaoResponse buscarPorId(@PathVariable Long id) {
        return ComissaoRestMapper.paraResponse(service.buscarPorId(id));
    }

    @GetMapping("/comissoes/{id}/parcelas")
    public List<ParcelaComissaoResponse> listarParcelas(@PathVariable Long id) {
        return service.listarParcelas(id).stream().map(ComissaoRestMapper::paraResponse).toList();
    }

    @PostMapping("/comissoes/{id}/cancelar")
    @Operation(summary = "Cancela a comissao (definitivo; recusado se ja houver valor recebido)")
    public ComissaoResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelamentoRequest request) {
        return ComissaoRestMapper.paraResponse(service.cancelar(ComissaoRestMapper.paraCancelar(id, request)));
    }

    @GetMapping("/comissoes/{id}/recebimentos")
    @Operation(summary = "Recebimentos de todas as parcelas da comissao")
    public List<RecebimentoResponse> listarRecebimentos(@PathVariable Long id) {
        return recebimentoService.listarPorComissao(id).stream().map(FinanceiroRestMapper::paraResponse).toList();
    }

    @GetMapping("/parcelas-comissao/{id}/situacao")
    @Operation(summary = "Totais recebido, estornado e saldo da parcela")
    public SituacaoParcelaResponse consultarSituacaoParcela(@PathVariable Long id) {
        return FinanceiroRestMapper.paraResponse(recebimentoService.consultarSituacaoParcela(id));
    }

    @GetMapping("/parcelas-comissao/{id}/recebimentos")
    public List<RecebimentoResponse> listarRecebimentosDaParcela(@PathVariable Long id) {
        return recebimentoService.listarPorParcela(id).stream().map(FinanceiroRestMapper::paraResponse).toList();
    }
}
