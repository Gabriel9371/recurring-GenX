import type { RegraComissao } from '../../api/types'
import { formatarMoeda, formatarPercentual, pluralizar } from '../../lib/format'
import { BASE_CALCULO, type Rotulo } from '../../lib/labels'

type CalculoRegra = Pick<RegraComissao, 'baseCalculo' | 'tipoCalculo' | 'percentual' | 'valorFixo' | 'quantidadeParcelas'> & {
  recorrente?: boolean
}

/** "10% da mensalidade em 3 parcelas" ou "5% da mensalidade por mês". */
export function descreverCalculo(regra: CalculoRegra): string {
  const base = BASE_CALCULO[regra.baseCalculo].toLowerCase()
  const de = regra.baseCalculo === 'VALOR_UNICO' ? 'do' : 'da'
  const parcelas = regra.recorrente
    ? 'por mês'
    : `em ${pluralizar(regra.quantidadeParcelas, 'parcela', 'parcelas')}`
  switch (regra.tipoCalculo) {
    case 'PERCENTUAL':
      return `${formatarPercentual(regra.percentual)} ${de} ${base} ${parcelas}`
    case 'VALOR_FIXO':
      return `${formatarMoeda(regra.valorFixo)} fixos ${parcelas}`
    case 'VALOR_INTEGRAL':
      return `100% ${de} ${base} ${parcelas}`
  }
}

/** Situação da regra na data: inativa, futura, encerrada ou vigente. */
export function situacaoRegra(regra: RegraComissao, hoje: string): Rotulo {
  if (!regra.ativo) return { texto: 'Inativa', tom: 'neutro' }
  if (regra.vigenciaInicio > hoje) return { texto: 'Futura', tom: 'ceu' }
  if (regra.vigenciaFim && regra.vigenciaFim < hoje) return { texto: 'Encerrada', tom: 'neutro' }
  return { texto: 'Em vigor', tom: 'menta' }
}
