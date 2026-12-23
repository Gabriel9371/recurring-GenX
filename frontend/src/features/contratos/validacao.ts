import { lerMoeda } from '../../lib/format'

export const limiteTexto = { value: 5000, message: 'Use no máximo 5.000 caracteres.' }

export function validarMoedaOpcional(texto: string): true | string {
  return !Number.isNaN(lerMoeda(texto)) || 'Use um valor como 1.500,00 (até duas casas decimais).'
}

export function validarDia(texto: string, obrigatorio: boolean): true | string {
  const limpo = texto.trim()
  if (limpo === '') return !obrigatorio || 'Contratos ativos ou suspensos precisam do dia de vencimento.'
  return (/^\d{1,2}$/.test(limpo) && Number(limpo) >= 1 && Number(limpo) <= 31) || 'Informe um dia de 1 a 31.'
}

export function validarFim(fim: string, inicio: string): true | string {
  return !fim || !inicio || fim >= inicio || 'Precisa ser igual ou posterior ao início.'
}
