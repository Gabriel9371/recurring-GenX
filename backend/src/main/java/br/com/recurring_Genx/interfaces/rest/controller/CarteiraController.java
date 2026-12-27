package br.com.recurring_Genx.interfaces.rest.controller;

import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.PAGINA_PADRAO;
import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.TAMANHO_MAXIMO;
import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.TAMANHO_PADRAO;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.recebimento.CarteiraService;
import br.com.recurring_Genx.interfaces.rest.dto.request.ParcelaFiltroRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.PaginaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ParcelaCarteiraResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ResumoFinanceiroResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.TotaisCarteiraResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.FinanceiroRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Parcelas de comissao de todas as vendas: a receber, atrasadas e recebidas. So consulta. */
@RestController
@RequestMapping("/api/v1/parcelas-comissao")
@Tag(name = "Comissoes a receber")
public class CarteiraController {

    private final CarteiraService service;

    public CarteiraController(CarteiraService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Pesquisa parcelas de comissoes ativas por cliente, situacao e intervalo da data prevista")
    public PaginaResponse<ParcelaCarteiraResponse> pesquisar(@Valid @ModelAttribute ParcelaFiltroRequest filtro,
            @RequestParam(defaultValue = PAGINA_PADRAO) @Min(0) int pagina,
            @RequestParam(defaultValue = TAMANHO_PADRAO) @Min(1) @Max(TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(service.pesquisar(FinanceiroRestMapper.paraFiltro(filtro),
                Paginacao.de(pagina, tamanho)), FinanceiroRestMapper::paraResponse);
    }

    @GetMapping("/totais")
    @Operation(summary = "Totais da mesma pesquisa, somando todas as paginas")
    public TotaisCarteiraResponse somar(@Valid @ModelAttribute ParcelaFiltroRequest filtro) {
        return FinanceiroRestMapper.paraResponse(service.somar(FinanceiroRestMapper.paraFiltro(filtro)));
    }

    @GetMapping("/resumo")
    @Operation(summary = "Total a receber, atrasado, proxima data prevista e recebido no mes corrente")
    public ResumoFinanceiroResponse resumir() {
        return FinanceiroRestMapper.paraResponse(service.resumir());
    }
}
