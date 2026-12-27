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
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.venda.VendaService;
import br.com.recurring_Genx.interfaces.rest.dto.request.CancelamentoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.FecharVendaRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.ObservacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.VendaFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.VendaRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ComissaoMensalResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ContratoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.PaginaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.VendaFechadaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.VendaResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.ComissaoRestMapper;
import br.com.recurring_Genx.interfaces.rest.mapper.ContratoRestMapper;
import br.com.recurring_Genx.interfaces.rest.mapper.VendaRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Vendas e suas transicoes (fechar, perder, cancelar). Nao ha exclusao. */
@RestController
@RequestMapping("/api/v1/vendas")
@Tag(name = "Vendas")
public class VendaController {

    private final VendaService service;
    private final ContratoService contratoService;
    private final ComissaoMensalService comissaoMensalService;

    public VendaController(VendaService service, ContratoService contratoService,
            ComissaoMensalService comissaoMensalService) {
        this.service = service;
        this.contratoService = contratoService;
        this.comissaoMensalService = comissaoMensalService;
    }

    @PostMapping
    @Operation(summary = "Cria uma venda EM_NEGOCIACAO")
    public ResponseEntity<VendaResponse> criar(@Valid @RequestBody VendaRequest request) {
        VendaResponse criada = VendaRestMapper.paraResponse(service.criar(VendaRestMapper.paraCriar(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/vendas/{id}", criada.id())).body(criada);
    }

    @GetMapping("/{id}")
    public VendaResponse buscarPorId(@PathVariable Long id) {
        return VendaRestMapper.paraResponse(service.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Pesquisa por cliente, produto, negociação, status e intervalo da data da venda")
    public PaginaResponse<VendaResponse> pesquisar(@Valid @ModelAttribute VendaFiltroRequest filtro,
            @RequestParam(defaultValue = PAGINA_PADRAO) @Min(0) int pagina,
            @RequestParam(defaultValue = TAMANHO_PADRAO) @Min(1) @Max(TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(service.pesquisar(VendaRestMapper.paraFiltro(filtro), Paginacao.de(pagina, tamanho)),
                VendaRestMapper::paraResponse);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Substitui os dados comerciais (só EM_NEGOCIACAO)")
    public VendaResponse atualizar(@PathVariable Long id, @Valid @RequestBody VendaRequest request) {
        return VendaRestMapper.paraResponse(service.atualizar(VendaRestMapper.paraAtualizar(id, request)));
    }

    @PutMapping("/{id}/observacao")
    @Operation(summary = "Altera só a observação (em qualquer status)")
    public VendaResponse atualizarObservacao(@PathVariable Long id, @Valid @RequestBody ObservacaoRequest request) {
        return VendaRestMapper.paraResponse(service.atualizarObservacao(VendaRestMapper.paraObservacao(id, request)));
    }

    @PostMapping("/{id}/fechar")
    @Operation(summary = "Fecha a venda e gera a comissão na mesma transação")
    public VendaFechadaResponse fechar(@PathVariable Long id, @Valid @RequestBody FecharVendaRequest request) {
        return VendaRestMapper.paraResponse(service.fechar(VendaRestMapper.paraFechar(id, request)));
    }

    @PostMapping("/{id}/perder")
    @Operation(summary = "Marca a venda como PERDIDA")
    public VendaResponse perder(@PathVariable Long id) {
        return VendaRestMapper.paraResponse(service.perder(id));
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancela a venda (com comissão ativa, cancele a comissão antes)")
    public VendaResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelamentoRequest request) {
        return VendaRestMapper.paraResponse(service.cancelar(VendaRestMapper.paraCancelar(id, request)));
    }

    @GetMapping("/{id}/comissao")
    @Operation(summary = "Comissão do fechamento da venda (404 se não houver)")
    public ComissaoResponse buscarComissao(@PathVariable Long id) {
        return service.buscarComissao(id)
                .map(ComissaoRestMapper::paraResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Comissão da venda", id));
    }

    @GetMapping("/{id}/comissoes-mensais")
    @Operation(summary = "Comissões mensais do contrato da venda, da mais recente para a mais antiga")
    public List<ComissaoMensalResponse> listarComissoesMensais(@PathVariable Long id) {
        return comissaoMensalService.listarPorVenda(id).stream().map(ComissaoRestMapper::paraResponse).toList();
    }

    @GetMapping("/{id}/contrato")
    @Operation(summary = "Contrato da venda (404 se a venda não tem contrato)")
    public ContratoResponse buscarContrato(@PathVariable Long id) {
        return contratoService.buscarPorVenda(id)
                .map(ContratoRestMapper::paraResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato da venda", id));
    }
}
