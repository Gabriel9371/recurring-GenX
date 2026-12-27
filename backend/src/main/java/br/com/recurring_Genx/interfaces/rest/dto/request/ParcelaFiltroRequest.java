package br.com.recurring_Genx.interfaces.rest.dto.request;

import java.time.LocalDate;

import br.com.recurring_Genx.application.recebimento.FiltroSituacaoParcela;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;

/** Filtros opcionais da pesquisa de parcelas de comissao (parametros de consulta). */
public record ParcelaFiltroRequest(
        @Positive Long clienteId,
        FiltroSituacaoParcela situacao,
        LocalDate dataPrevistaDe,
        LocalDate dataPrevistaAte) {

    @Hidden
    @AssertTrue(message = "dataPrevistaAte deve ser igual ou posterior a dataPrevistaDe")
    public boolean isIntervaloValido() {
        return dataPrevistaDe == null || dataPrevistaAte == null || !dataPrevistaAte.isBefore(dataPrevistaDe);
    }
}
