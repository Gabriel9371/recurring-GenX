package br.com.recurring_Genx.interfaces.rest.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.catalogo.CatalogoService;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.interfaces.rest.dto.response.CategoriaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ProdutoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RegraComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.CatalogoRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Catalogo: somente consulta. A camada de aplicacao ainda nao tem casos de uso de
 * cadastro de categoria, produto ou regra de comissao.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Catalogo")
public class CatalogoController {

    private final CatalogoService service;

    public CatalogoController(CatalogoService service) {
        this.service = service;
    }

    @GetMapping("/categorias")
    @Operation(summary = "Categorias ativas, por nome")
    public List<CategoriaResponse> listarCategorias() {
        return service.listarCategoriasAtivas().stream().map(CatalogoRestMapper::paraResponse).toList();
    }

    @GetMapping("/produtos")
    @Operation(summary = "Produtos ativos, por nome")
    public List<ProdutoResponse> listarProdutos() {
        return service.listarProdutosAtivos().stream().map(CatalogoRestMapper::paraResponse).toList();
    }

    @GetMapping("/produtos/{id}")
    public ProdutoResponse buscarProduto(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(service.buscarProduto(id));
    }

    @GetMapping("/produtos/{id}/regra-comissao-vigente")
    @Operation(summary = "Regra de comissao ativa e vigente do produto na data (404 se nenhuma)")
    public RegraComissaoResponse buscarRegraVigente(@PathVariable Long id, @RequestParam LocalDate data) {
        return service.buscarRegraVigente(id, data)
                .map(CatalogoRestMapper::paraResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Regra de comissao vigente do produto " + id + " em", data));
    }
}
