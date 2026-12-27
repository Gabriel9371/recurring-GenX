package br.com.recurring_Genx.interfaces.rest.controller;

import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.PAGINA_PADRAO;
import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.TAMANHO_MAXIMO;
import static br.com.recurring_Genx.interfaces.rest.controller.Paginacao.TAMANHO_PADRAO;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.cliente.ClienteService;
import br.com.recurring_Genx.interfaces.rest.dto.request.ClienteRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.ClienteResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.PaginaResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.ClienteRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Clientes. Nao ha exclusao: clientes sao inativados (e podem ser reativados). */
@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cadastra um cliente")
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest request) {
        ClienteResponse criado = ClienteRestMapper.paraResponse(service.criar(ClienteRestMapper.paraCriar(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/clientes/{id}", criado.id())).body(criado);
    }

    @GetMapping("/{id}")
    public ClienteResponse buscarPorId(@PathVariable Long id) {
        return ClienteRestMapper.paraResponse(service.buscarPorId(id));
    }

    @GetMapping("/por-documento")
    @Operation(summary = "Busca pelo documento (CPF/CNPJ, com ou sem máscara)")
    public ClienteResponse buscarPorDocumento(@RequestParam @NotBlank @Size(max = 20) String documento) {
        return ClienteRestMapper.paraResponse(service.buscarPorDocumento(documento));
    }

    @GetMapping
    @Operation(summary = "Pesquisa por parte do nome ou do CPF/CNPJ (vazio lista todos), ordenado por nome")
    public PaginaResponse<ClienteResponse> pesquisar(
            @RequestParam(required = false) @Size(max = 200) String busca,
            @RequestParam(defaultValue = PAGINA_PADRAO) @Min(0) int pagina,
            @RequestParam(defaultValue = TAMANHO_PADRAO) @Min(1) @Max(TAMANHO_MAXIMO) int tamanho) {
        return PaginaResponse.de(service.pesquisar(busca, Paginacao.de(pagina, tamanho)),
                ClienteRestMapper::paraResponse);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Substitui os dados do cliente")
    public ClienteResponse atualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return ClienteRestMapper.paraResponse(service.atualizar(ClienteRestMapper.paraAtualizar(id, request)));
    }

    @PostMapping("/{id}/inativar")
    @Operation(summary = "Inativa o cliente (idempotente)")
    public ClienteResponse inativar(@PathVariable Long id) {
        return ClienteRestMapper.paraResponse(service.inativar(id));
    }

    @PostMapping("/{id}/ativar")
    @Operation(summary = "Reativa o cliente")
    public ClienteResponse ativar(@PathVariable Long id) {
        return ClienteRestMapper.paraResponse(service.ativar(id));
    }
}
