package br.com.recurring_Genx.interfaces.rest.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.recurring_Genx.application.estorno.EstornoService;
import br.com.recurring_Genx.application.recebimento.RecebimentoService;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegistrarRecebimentoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.EstornoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RecebimentoResponse;
import br.com.recurring_Genx.interfaces.rest.mapper.FinanceiroRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Recebimentos: append-only (sem edicao nem exclusao; correcoes sao feitas por estorno). */
@RestController
@RequestMapping("/api/v1/recebimentos")
@Tag(name = "Recebimentos")
public class RecebimentoController {

    private final RecebimentoService service;
    private final EstornoService estornoService;

    public RecebimentoController(RecebimentoService service, EstornoService estornoService) {
        this.service = service;
        this.estornoService = estornoService;
    }

    @PostMapping
    @Operation(summary = "Registra um recebimento de parcela de comissao (limitado ao saldo da parcela)")
    public ResponseEntity<RecebimentoResponse> registrar(@Valid @RequestBody RegistrarRecebimentoRequest request) {
        RecebimentoResponse criado = FinanceiroRestMapper.paraResponse(
                service.registrar(FinanceiroRestMapper.paraCommand(request)));
        return ResponseEntity.created(Localizacao.de("/api/v1/recebimentos/{id}", criado.id())).body(criado);
    }

    @GetMapping("/{id}")
    public RecebimentoResponse buscarPorId(@PathVariable Long id) {
        return FinanceiroRestMapper.paraResponse(service.buscarPorId(id));
    }

    @GetMapping("/{id}/estornos")
    public List<EstornoResponse> listarEstornos(@PathVariable Long id) {
        return estornoService.listarPorRecebimento(id).stream().map(FinanceiroRestMapper::paraResponse).toList();
    }
}
