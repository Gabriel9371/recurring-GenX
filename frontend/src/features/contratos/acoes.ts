import type { Contrato, StatusContrato } from '../../api/types'
import { hojeISO } from '../../lib/format'

export type AcaoContrato = 'ativar' | 'reativar' | 'renovar' | 'suspender' | 'editar' | 'cancelar'

/**
 * Ações oferecidas em cada status. É uma escolha de uso da interface: a API
 * não impõe sequência de status e aceitaria outras combinações.
 */
export const ACOES_POR_STATUS: Record<StatusContrato, readonly AcaoContrato[]> = {
  PENDENTE: ['ativar', 'editar', 'cancelar'],
  ATIVO: ['renovar', 'editar', 'suspender', 'cancelar'],
  SUSPENSO: ['reativar', 'renovar', 'editar', 'cancelar'],
  CANCELADO: [],
}

/**
 * Contrato ainda ativo no cadastro, mas com a data de fim já passada.
 * Só informa: nada muda o status automaticamente.
 */
export function vigenciaEncerrada(contrato: Pick<Contrato, 'status' | 'dataFim'>, hoje = hojeISO()): boolean {
  return contrato.status === 'ATIVO' && contrato.dataFim !== null && contrato.dataFim < hoje
}
