package br.com.recurring_Genx.interfaces.rest.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.estorno.EstornoService;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegistrarEstornoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.EstornoResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.FinanceiroRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Estornos: append-only (sem edicao nem exclusao). */
@RestController
@RequestMapping("/api/v1/estornos")
@Tag(name = "Estornos")
public class EstornoController {

    private final EstornoService service;

    public EstornoController(EstornoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Estorna (total ou parcialmente) um recebimento")
    public ResponseEntity<EstornoResponse> registrar(@Valid @RequestBody RegistrarEstornoRequest request) {
        EstornoResponse criado = FinanceiroRestMapper.paraResponse(
                service.registrar(FinanceiroRestMapper.paraCommand(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/estornos/{id}", criado.id())).body(criado);
    }

    @GetMapping("/{id}")
    public EstornoResponse buscarPorId(@PathVariable Long id) {
        return FinanceiroRestMapper.paraResponse(service.buscarPorId(id));
    }
}
