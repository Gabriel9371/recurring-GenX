package br.com.recurring_Genx.application.comissao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import br.com.recurring_Genx.domain.enums.StatusComissao;

public record ComissaoResult(
        Long id,
        Long vendaId,
        RegraAplicadaResult regraAplicada,
        BigDecimal valorBase,
        BigDecimal valorTotal,
        StatusComissao status,
        LocalDate dataCancelamento,
        String motivoCancelamento,
        List<ParcelaComissaoResult> parcelas,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm) {
}
