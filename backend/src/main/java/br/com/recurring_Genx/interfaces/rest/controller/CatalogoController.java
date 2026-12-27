package br.com.recurring_Genx.interfaces.rest.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.catalogo.CadastroCatalogoService;
import br.com.recurring_Genx.application.catalogo.CatalogoService;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.interfaces.rest.dto.request.CategoriaRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.ProdutoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegraComissaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.CategoriaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ProdutoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RegraComissaoResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.CatalogoRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Catalogo: categorias, produtos e regras de comissao. Nao ha exclusao, so inativacao. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Catalogo")
public class CatalogoController {

    private final CatalogoService service;
    private final CadastroCatalogoService cadastro;

    public CatalogoController(CatalogoService service, CadastroCatalogoService cadastro) {
        this.service = service;
        this.cadastro = cadastro;
    }

    // ----------------------------------------------------------- categorias

    @GetMapping("/categorias")
    @Operation(summary = "Categorias por nome (so as ativas, salvo incluirInativas)")
    public List<CategoriaResponse> listarCategorias(@RequestParam(defaultValue = "false") boolean incluirInativas) {
        return (incluirInativas ? service.listarCategorias() : service.listarCategoriasAtivas()).stream()
                .map(CatalogoRestMapper::paraResponse).toList();
    }

    @PostMapping("/categorias")
    @Operation(summary = "Cadastra uma categoria")
    public ResponseEntity<CategoriaResponse> criarCategoria(@Valid @RequestBody CategoriaRequest request) {
        CategoriaResponse criada = CatalogoRestMapper.paraResponse(
                cadastro.criarCategoria(CatalogoRestMapper.paraCommand(request)));
        return ResponseEntity.status(201).body(criada);
    }

    @PutMapping("/categorias/{id}")
    @Operation(summary = "Substitui os dados da categoria")
    public CategoriaResponse atualizarCategoria(@PathVariable Long id, @Valid @RequestBody CategoriaRequest request) {
        return CatalogoRestMapper.paraResponse(
                cadastro.atualizarCategoria(id, CatalogoRestMapper.paraCommand(request)));
    }

    @PostMapping("/categorias/{id}/inativar")
    @Operation(summary = "Inativa a categoria (idempotente); os produtos dela nao mudam")
    public CategoriaResponse inativarCategoria(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(cadastro.definirCategoriaAtiva(id, false));
    }

    @PostMapping("/categorias/{id}/ativar")
    @Operation(summary = "Reativa a categoria")
    public CategoriaResponse ativarCategoria(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(cadastro.definirCategoriaAtiva(id, true));
    }

    // ------------------------------------------------------------- produtos

    @GetMapping("/produtos")
    @Operation(summary = "Produtos por nome (so os ativos, salvo incluirInativos)")
    public List<ProdutoResponse> listarProdutos(@RequestParam(defaultValue = "false") boolean incluirInativos) {
        return (incluirInativos ? service.listarProdutos() : service.listarProdutosAtivos()).stream()
                .map(CatalogoRestMapper::paraResponse).toList();
    }

    @GetMapping("/produtos/{id}")
    public ProdutoResponse buscarProduto(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(service.buscarProduto(id));
    }

    @PostMapping("/produtos")
    @Operation(summary = "Cadastra um produto")
    public ResponseEntity<ProdutoResponse> criarProduto(@Valid @RequestBody ProdutoRequest request) {
        ProdutoResponse criado = CatalogoRestMapper.paraResponse(
                cadastro.criarProduto(CatalogoRestMapper.paraCommand(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/produtos/{id}", criado.id())).body(criado);
    }

    @PutMapping("/produtos/{id}")
    @Operation(summary = "Substitui os dados do produto (o modelo de cobranca nao muda se ja ha vendas)")
    public ProdutoResponse atualizarProduto(@PathVariable Long id, @Valid @RequestBody ProdutoRequest request) {
        return CatalogoRestMapper.paraResponse(cadastro.atualizarProduto(id, CatalogoRestMapper.paraCommand(request)));
    }

    @PostMapping("/produtos/{id}/inativar")
    @Operation(summary = "Inativa o produto (idempotente); vendas existentes nao mudam")
    public ProdutoResponse inativarProduto(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(cadastro.definirProdutoAtivo(id, false));
    }

    @PostMapping("/produtos/{id}/ativar")
    @Operation(summary = "Reativa o produto")
    public ProdutoResponse ativarProduto(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(cadastro.definirProdutoAtivo(id, true));
    }

    // --------------------------------------------------- regras de comissao

    @GetMapping("/produtos/{id}/regra-comissao-vigente")
    @Operation(summary = "Regra de comissao do fechamento, ativa e vigente do produto na data (404 se nenhuma)")
    public RegraComissaoResponse buscarRegraVigente(@PathVariable Long id, @RequestParam LocalDate data) {
        return service.buscarRegraVigente(id, data)
                .map(CatalogoRestMapper::paraResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Regra de comissao vigente do produto " + id + " em", data));
    }

    @GetMapping("/produtos/{id}/regras-comissao")
    @Operation(summary = "Todas as regras de comissao do produto, da vigencia mais recente para a mais antiga")
    public List<RegraComissaoResponse> listarRegras(@PathVariable Long id) {
        return service.listarRegras(id).stream().map(CatalogoRestMapper::paraResponse).toList();
    }

    @PostMapping("/produtos/{id}/regras-comissao")
    @Operation(summary = "Cadastra uma regra de comissao para o produto")
    public ResponseEntity<RegraComissaoResponse> criarRegra(@PathVariable Long id,
            @Valid @RequestBody RegraComissaoRequest request) {
        RegraComissaoResponse criada = CatalogoRestMapper.paraResponse(
                cadastro.criarRegra(id, CatalogoRestMapper.paraCommand(request)));
        return ResponseEntity.status(201).body(criada);
    }

    @PutMapping("/regras-comissao/{id}")
    @Operation(summary = "Substitui os dados da regra (depois de usada, so nome, descricao e fim da vigencia)")
    public RegraComissaoResponse atualizarRegra(@PathVariable Long id,
            @Valid @RequestBody RegraComissaoRequest request) {
        return CatalogoRestMapper.paraResponse(cadastro.atualizarRegra(id, CatalogoRestMapper.paraCommand(request)));
    }

    @PostMapping("/regras-comissao/{id}/inativar")
    @Operation(summary = "Inativa a regra (idempotente); comissoes ja geradas nao mudam")
    public RegraComissaoResponse inativarRegra(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(cadastro.definirRegraAtiva(id, false));
    }

    @PostMapping("/regras-comissao/{id}/ativar")
    @Operation(summary = "Reativa a regra (recusado se outra regra ativa cobre o periodo)")
    public RegraComissaoResponse ativarRegra(@PathVariable Long id) {
        return CatalogoRestMapper.paraResponse(cadastro.definirRegraAtiva(id, true));
    }
}
