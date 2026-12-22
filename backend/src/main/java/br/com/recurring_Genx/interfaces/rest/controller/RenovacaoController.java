package br.com.recurring_Genx.interfaces.rest.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.renovacao.RenovacaoService;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegistrarRenovacaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.RenovacaoResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.ContratoRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Renovacoes: append-only (sem edicao nem exclusao). Listagem em {@code /contratos/{id}/renovacoes}. */
@RestController
@RequestMapping("/api/v1/renovacoes")
@Tag(name = "Renovacoes")
public class RenovacaoController {

    private final RenovacaoService service;

    public RenovacaoController(RenovacaoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Registra a renovacao (numero sequencial) e atualiza o contrato")
    public ResponseEntity<RenovacaoResponse> registrar(@Valid @RequestBody RegistrarRenovacaoRequest request) {
        RenovacaoResponse criada = ContratoRestMapper.paraResponse(
                service.registrar(ContratoRestMapper.paraRenovacao(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/renovacoes/{id}", criada.id())).body(criada);
    }

    @GetMapping("/{id}")
    public RenovacaoResponse buscarPorId(@PathVariable Long id) {
        return ContratoRestMapper.paraResponse(service.buscarPorId(id));
    }
}
