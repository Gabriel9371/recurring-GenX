package br.com.recurring_Genx.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import br.com.recurring_Genx.domain.enums.StatusComissao;


public record ComissaoResponse(
        Long id,
        Long vendaId,
        RegraAplicadaResponse regraAplicada,
        BigDecimal valorBase,
        BigDecimal valorTotal,
        StatusComissao status,
        LocalDate dataCancelamento,
        String motivoCancelamento,
        List<ParcelaComissaoResponse> parcelas,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
