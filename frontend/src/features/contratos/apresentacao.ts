import type { Contrato, HistoricoContrato } from '../../api/types'
import { formatarData, formatarMoeda, TRACO } from '../../lib/format'
import { STATUS_CONTRATO } from '../../lib/labels'

export function descreverVigencia({ dataInicio, dataFim }: Pick<Contrato, 'dataInicio' | 'dataFim'>): string {
  if (dataInicio && dataFim) return `${formatarData(dataInicio)} a ${formatarData(dataFim)}`
  if (dataInicio) return `Desde ${formatarData(dataInicio)}`
  if (dataFim) return `Até ${formatarData(dataFim)}`
  return TRACO
}

export function descreverVencimento(dia: number | null): string {
  return dia === null ? TRACO : `Dia ${dia}`
}

export interface MudancaContrato {
  campo: string
  /** Ausente no registro de criação. */
  de?: string
  para: string
}

/** O que mudou em um registro do histórico, comparando os valores de antes e depois. */
export function listarMudancas(h: HistoricoContrato): MudancaContrato[] {
  const criacao = h.statusAnterior === null
  const data = (iso: string | null) => (iso ? formatarData(iso) : 'sem data')
  const moeda = (valor: number | null) => (valor === null ? 'não informada' : formatarMoeda(valor))
  const dia = (valor: number | null) => (valor === null ? 'não informado' : `dia ${valor}`)
  const status = (valor: HistoricoContrato['statusNovo']) => (valor ? STATUS_CONTRATO[valor].texto : TRACO)

  const campos = [
    { campo: 'Status', antes: h.statusAnterior, depois: h.statusNovo, de: status(h.statusAnterior), para: status(h.statusNovo) },
    {
      campo: 'Mensalidade',
      antes: h.valorMensalidadeAnterior,
      depois: h.valorMensalidadeNovo,
      de: moeda(h.valorMensalidadeAnterior),
      para: moeda(h.valorMensalidadeNovo),
    },
    {
      campo: 'Vencimento',
      antes: h.diaVencimentoAnterior,
      depois: h.diaVencimentoNovo,
      de: dia(h.diaVencimentoAnterior),
      para: dia(h.diaVencimentoNovo),
    },
    { campo: 'Início', antes: h.dataInicioAnterior, depois: h.dataInicioNovo, de: data(h.dataInicioAnterior), para: data(h.dataInicioNovo) },
    { campo: 'Fim', antes: h.dataFimAnterior, depois: h.dataFimNovo, de: data(h.dataFimAnterior), para: data(h.dataFimNovo) },
  ]
  return campos
    .filter((c) => c.antes !== c.depois)
    .map(({ campo, de, para }) => (criacao ? { campo, para } : { campo, de, para }))
}

/** Nome do evento em linguagem de quem usa o sistema. */
export function descreverEvento(h: HistoricoContrato, numeroRenovacao?: number): string {
  if (h.renovacaoId !== null) return numeroRenovacao ? `Renovação ${numeroRenovacao}` : 'Renovação'
  if (h.statusAnterior === null) return 'Contrato criado'
  if (h.statusAnterior !== h.statusNovo) {
    if (h.statusNovo === 'CANCELADO') return 'Contrato cancelado'
    if (h.statusNovo === 'SUSPENSO') return 'Contrato suspenso'
    if (h.statusNovo === 'ATIVO') return h.statusAnterior === 'SUSPENSO' ? 'Contrato reativado' : 'Contrato ativado'
    return 'Status alterado'
  }
  return 'Dados alterados'
}

/** Sem motivo informado, o backend grava "Renovação N" (antes, sem acento), que só repete o nome do evento. */
export function descreverMotivo(h: HistoricoContrato): string | null {
  if (h.renovacaoId !== null && /^Renova(cao|ção) \d+$/.test(h.motivo ?? '')) return null
  return h.motivo
}
