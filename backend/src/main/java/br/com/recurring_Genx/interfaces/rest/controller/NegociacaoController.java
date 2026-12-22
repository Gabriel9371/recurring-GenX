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

import br.com.recurring_Genx.application.negociacao.NegociacaoService;
import br.com.recurring_Genx.application.negociacao.VincularVendaCommand;
import br.com.recurring_Genx.interfaces.rest.dto.request.AtualizarNegociacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.CriarNegociacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.NegociacaoFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.NegociacaoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.PaginaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.VendaResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.NegociacaoRestMapper;
import br.com.recurring_Genx.interfaces.rest.mapper.VendaRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1/negociacoes")
@Tag(name = "Negociacoes")
public class NegociacaoController {

    private final NegociacaoService service;

    public NegociacaoController(NegociacaoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<NegociacaoResponse> criar(@Valid @RequestBody CriarNegociacaoRequest request) {
        NegociacaoResponse criada = NegociacaoRestMapper.paraResponse(
                service.criar(NegociacaoRestMapper.paraCriar(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/negociacoes/{id}", criada.id())).body(criada);
    }

    @GetMapping("/{id}")
    public NegociacaoResponse buscarPorId(@PathVariable Long id) {
        return NegociacaoRestMapper.paraResponse(service.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Pesquisa por cliente e/ou parte do titulo")
    public PaginaResponse<NegociacaoResponse> pesquisar(@Valid @ModelAttribute NegociacaoFiltroRequest filtro,
            @RequestParam(defaultValue = PAGINA_PADRAO) @Min(0) int pagina,
            @RequestParam(defaultValue = TAMANHO_PADRAO) @Min(1) @Max(TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(service.pesquisar(NegociacaoRestMapper.paraFiltro(filtro),
                Paginacao.de(pagina, tamanho)), NegociacaoRestMapper::paraResponse);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Substitui titulo, descricao e data de inicio")
    public NegociacaoResponse atualizar(@PathVariable Long id,
            @Valid @RequestBody AtualizarNegociacaoRequest request) {
        return NegociacaoRestMapper.paraResponse(service.atualizar(NegociacaoRestMapper.paraAtualizar(id, request)));
    }

    @PutMapping("/{id}/vendas/{vendaId}")
    @Operation(summary = "Vincula uma venda do mesmo cliente a negociacao")
    public VendaResponse vincularVenda(@PathVariable Long id, @PathVariable Long vendaId) {
        return VendaRestMapper.paraResponse(service.vincularVenda(new VincularVendaCommand(id, vendaId)));
    }

    @GetMapping("/{id}/vendas")
    public List<VendaResponse> listarVendas(@PathVariable Long id) {
        return service.listarVendas(id).stream().map(VendaRestMapper::paraResponse).toList();
    }
}
