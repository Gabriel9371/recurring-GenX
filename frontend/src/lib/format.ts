/*
 * Formatação para exibição (pt-BR). Nada aqui calcula valores financeiros:
 * os números vêm prontos da API e apenas são apresentados.
 */

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const percentual = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 4 })
const dataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

export const TRACO = '—'

export function formatarMoeda(valor: number | null | undefined): string {
  if (valor === null || valor === undefined) return TRACO
  return moeda.format(valor)
}

export function formatarPercentual(valor: number | null | undefined): string {
  if (valor === null || valor === undefined) return TRACO
  return `${percentual.format(valor)}%`
}

/** "2026-03-05" → "05/03/2026", sem passar por Date (evita deslocamento de fuso). */
export function formatarData(iso: string | null | undefined): string {
  if (!iso) return TRACO
  const [ano, mes, dia] = iso.slice(0, 10).split('-')
  if (!ano || !mes || !dia) return iso
  return `${dia}/${mes}/${ano}`
}

export function formatarDataHora(iso: string | null | undefined): string {
  if (!iso) return TRACO
  const data = new Date(iso)
  return Number.isNaN(data.getTime()) ? iso : dataHora.format(data)
}

/** Soma dias a uma data AAAA-MM-DD. Calcula em UTC para não depender do fuso. */
export function somarDias(iso: string, dias: number): string {
  const [ano, mes, dia] = iso.split('-').map(Number)
  return new Date(Date.UTC(ano, mes - 1, dia + dias)).toISOString().slice(0, 10)
}

/** "2026-12-31" → "2027-01-01". */
export function diaSeguinte(iso: string): string {
  return somarDias(iso, 1)
}

/** Data local de hoje no formato AAAA-MM-DD. */
export function hojeISO(agora: Date = new Date()): string {
  const ano = agora.getFullYear()
  const mes = String(agora.getMonth() + 1).padStart(2, '0')
  const dia = String(agora.getDate()).padStart(2, '0')
  return `${ano}-${mes}-${dia}`
}

/**
 * Lê um valor monetário digitado ("1.500,00", "1500,5", "1500.50", "R$ 20").
 * Devolve null para texto vazio e NaN para texto inválido ou com mais de
 * duas casas decimais (o backend recusa).
 */
export function lerMoeda(texto: string | null | undefined): number | null {
  if (texto === null || texto === undefined) return null
  let limpo = texto.replace(/R\$/gi, '').replace(/\s/g, '')
  if (limpo === '') return null
  if (limpo.includes(',')) {
    limpo = limpo.replace(/\./g, '').replace(',', '.')
  } else if (/^\d{1,3}(\.\d{3})+$/.test(limpo)) {
    // "1.500" sem vírgula: ponto como separador de milhar
    limpo = limpo.replace(/\./g, '')
  }
  if (!/^\d+(\.\d{1,2})?$/.test(limpo)) return Number.NaN
  return Number(limpo)
}

/** Número → texto editável no padrão pt-BR ("1500.5" → "1.500,50"). */
export function moedaParaCampo(valor: number | null | undefined): string {
  if (valor === null || valor === undefined) return ''
  return valor.toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** Texto opcional: espaços viram null, como o backend normaliza. */
export function textoOpcional(valor: string | null | undefined): string | null {
  const texto = valor?.trim() ?? ''
  return texto === '' ? null : texto
}

/** Texto para a data prevista de uma parcela, que pode não existir. */
export function descreverPrevisao(iso: string | null | undefined): string {
  return iso ? `prevista para ${formatarData(iso)}` : 'sem data prevista'
}

export function pluralizar(quantidade: number, singular: string, plural: string): string {
  return `${quantidade.toLocaleString('pt-BR')} ${quantidade === 1 ? singular : plural}`
}
