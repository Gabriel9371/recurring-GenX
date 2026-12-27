package br.com.recurring_Genx.interfaces.rest.controller;

import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.PAGINA_PADRAO;
import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.TAMANHO_MAXIMO;
import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.TAMANHO_PADRAO;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.comissao.ComissaoMensalService;
import br.com.recurring_Genx.application.contrato.ContratoService;
import br.com.recurring_Genx.application.contrato.HistoricoContratoService;
import br.com.recurring_Genx.application.renovacao.RenovacaoService;
import br.com.recurring_Genx.interfaces.rest.dto.request.AlterarStatusContratoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.AtualizarContratoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.ContratoFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.CriarContratoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ContratoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.HistoricoContratoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.PaginaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RecorrenciaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RenovacaoResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.ContratoRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Contratos, com o historico (somente leitura, gerado pelo banco) e a lista de
 * renovacoes. A venda vinculada nunca muda; nao ha exclusao.
 */
@RestController
@RequestMapping("/api/v1/contratos")
@Tag(name = "Contratos")
public class ContratoController {

    private final ContratoService service;
    private final HistoricoContratoService historicoService;
    private final RenovacaoService renovacaoService;
    private final ComissaoMensalService comissaoMensalService;

    public ContratoController(ContratoService service, HistoricoContratoService historicoService,
            RenovacaoService renovacaoService, ComissaoMensalService comissaoMensalService) {
        this.service = service;
        this.historicoService = historicoService;
        this.renovacaoService = renovacaoService;
        this.comissaoMensalService = comissaoMensalService;
    }

    @PostMapping
    @Operation(summary = "Cria o contrato (PENDENTE) de uma venda FECHADA de produto recorrente")
    public ResponseEntity<ContratoResponse> criar(@Valid @RequestBody CriarContratoRequest request) {
        ContratoResponse criado = ContratoRestMapper.paraResponse(service.criar(ContratoRestMapper.paraCriar(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/contratos/{id}", criado.id())).body(criado);
    }

    @GetMapping("/{id}")
    public ContratoResponse buscarPorId(@PathVariable Long id) {
        return ContratoRestMapper.paraResponse(service.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Pesquisa por cliente, status e fim da vigência (dataFimAte), mais recentes primeiro")
    public PaginaResponse<ContratoResponse> pesquisar(@Valid @ModelAttribute ContratoFiltroRequest filtro,
            @RequestParam(defaultValue = PAGINA_PADRAO) @Min(0) int pagina,
            @RequestParam(defaultValue = TAMANHO_PADRAO) @Min(1) @Max(TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(service.pesquisar(ContratoRestMapper.paraFiltro(filtro),
                Paginacao.de(pagina, tamanho)), ContratoRestMapper::paraResponse);
    }

    @GetMapping("/recorrencia")
    @Operation(summary = "Mensalidades dos contratos ativos e a comissão mensal que elas rendem")
    public RecorrenciaResponse resumirRecorrencia() {
        return ContratoRestMapper.paraResponse(comissaoMensalService.resumirRecorrencia());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Substitui datas, mensalidade, dia de vencimento e observação")
    public ContratoResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarContratoRequest request) {
        return ContratoRestMapper.paraResponse(service.atualizar(ContratoRestMapper.paraAtualizar(id, request)));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Altera o status (sem transições impostas; valem as regras do banco)")
    public ContratoResponse alterarStatus(@PathVariable Long id,
            @Valid @RequestBody AlterarStatusContratoRequest request) {
        return ContratoRestMapper.paraResponse(service.alterarStatus(ContratoRestMapper.paraAlterarStatus(id, request)));
    }

    @GetMapping("/{id}/historico")
    @Operation(summary = "Histórico do contrato, em ordem cronológica")
    public PaginaResponse<HistoricoContratoResponse> listarHistorico(@PathVariable Long id,
            @RequestParam(defaultValue = PAGINA_PADRAO) @Min(0) int pagina,
            @RequestParam(defaultValue = TAMANHO_PADRAO) @Min(1) @Max(TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(historicoService.listarPorContrato(id, Paginacao.de(pagina, tamanho)),
                ContratoRestMapper::paraResponse);
    }

    @GetMapping("/{id}/renovacoes")
    @Operation(summary = "Renovações do contrato, por número")
    public List<RenovacaoResponse> listarRenovacoes(@PathVariable Long id) {
        return renovacaoService.listarPorContrato(id).stream().map(ContratoRestMapper::paraResponse).toList();
    }
}
