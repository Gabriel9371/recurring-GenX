/*
 * Prévia da comissão mostrada antes de fechar a venda. Repete a conta do backend
 * (CalculoComissao e CalendarioRecebimento), que continua sendo quem grava os valores.
 */
import type { BaseCalculoComissao, RegraComissao, Venda } from '../../api/types'
import { formatarData, formatarMoeda } from '../../lib/format'

/** Mesmo valor de recurring-genx.comissao.dia-recebimento, no backend. */
const DIA_RECEBIMENTO = 20

export interface Previsao {
  total: number
  parcelas: { valor: number; data: string }[]
}

type ValoresDaVenda = Pick<Venda, 'valorUnico' | 'valorAdesao' | 'valorMensalidade'>

export function valorDaBase(base: BaseCalculoComissao, venda: ValoresDaVenda): number | null {
  return { VALOR_UNICO: venda.valorUnico, ADESAO: venda.valorAdesao, MENSALIDADE: venda.valorMensalidade }[base]
}

/** Total em centavos inteiros, para não acumular erro de ponto flutuante. */
function totalEmCentavos(regra: RegraComissao, base: number): number {
  const centavos = Math.round(base * 100)
  switch (regra.tipoCalculo) {
    case 'VALOR_INTEGRAL':
      return centavos
    case 'VALOR_FIXO':
      return Math.round((regra.valorFixo ?? 0) * 100)
    case 'PERCENTUAL':
      // percentual com até 4 casas; metade arredonda para cima
      return Math.floor((centavos * Math.round((regra.percentual ?? 0) * 10_000) + 500_000) / 1_000_000)
  }
}

/** Próximo dia de recebimento a partir da data (nela mesma, se cair no dia), mais n meses. */
function dataDaParcela(data: string, n: number): string {
  const [ano, mes, dia] = data.split('-').map(Number)
  const meses = mes - 1 + n + (dia > DIA_RECEBIMENTO ? 1 : 0)
  return new Date(Date.UTC(ano, meses, DIA_RECEBIMENTO)).toISOString().slice(0, 10)
}

/** Null quando falta na venda o valor usado na conta, ou quando não dá um centavo por parcela. */
export function preverComissao(regra: RegraComissao, venda: ValoresDaVenda, dataFechamento: string): Previsao | null {
  const base = valorDaBase(regra.baseCalculo, venda)
  if (base === null) return null
  const total = totalEmCentavos(regra, base)
  const n = regra.quantidadeParcelas
  const parcela = Math.floor(total / n)
  if (parcela < 1) return null
  return {
    total: total / 100,
    parcelas: Array.from({ length: n }, (_, i) => ({
      valor: (i === n - 1 ? total - parcela * (n - 1) : parcela) / 100,
      data: dataDaParcela(dataFechamento, i),
    })),
  }
}

/** "2x de R$ 45,00, em 20/01/2027 e 20/02/2027". */
export function descreverParcelas({ parcelas }: Previsao): string {
  const primeira = parcelas[0]
  const ultima = parcelas[parcelas.length - 1]
  if (parcelas.length === 1) return `De uma vez, em ${formatarData(primeira.data)}`
  const datas =
    parcelas.length === 2
      ? `em ${formatarData(primeira.data)} e ${formatarData(ultima.data)}`
      : `todo mês, de ${formatarData(primeira.data)} a ${formatarData(ultima.data)}`
  const sobra = ultima.valor === primeira.valor ? '' : ` (a última de ${formatarMoeda(ultima.valor)})`
  return `${parcelas.length}x de ${formatarMoeda(primeira.valor)}${sobra}, ${datas}`
}
