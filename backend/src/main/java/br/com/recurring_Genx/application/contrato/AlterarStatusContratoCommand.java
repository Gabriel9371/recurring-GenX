package br.com.recurring_Genx.application.contrato;

import br.com.recurring_Genx.domain.enums.StatusContrato;

/** @param motivo opcional; gravado no historico */
public record AlterarStatusContratoCommand(Long id, StatusContrato status, String motivo) {
}
