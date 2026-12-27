import { expect, it } from 'vitest'
import type { RegraComissao } from '../../api/types'
import { descreverParcelas, preverComissao } from './previsao'

const regra = (dados: Partial<RegraComissao>) =>
  ({
    baseCalculo: 'VALOR_UNICO',
    tipoCalculo: 'VALOR_INTEGRAL',
    percentual: null,
    valorFixo: null,
    quantidadeParcelas: 1,
    ...dados,
  }) as RegraComissao
const venda = { valorUnico: 100, valorAdesao: null, valorMensalidade: 90 }
const texto = (r: RegraComissao, data: string) =>
  descreverParcelas(preverComissao(r, venda, data)!).replace(/\s/g, ' ')

it('valor fixo em 2 vezes, sempre no dia 20', () => {
  const smart = regra({ baseCalculo: 'MENSALIDADE', tipoCalculo: 'VALOR_FIXO', valorFixo: 90, quantidadeParcelas: 2 })
  expect(texto(smart, '2026-12-27')).toBe('2x de R$ 45,00, em 20/01/2027 e 20/02/2027')
  expect(texto(smart, '2026-12-20')).toBe('2x de R$ 45,00, em 20/12/2026 e 20/01/2027')
  expect(texto(smart, '2026-12-21')).toBe('2x de R$ 45,00, em 20/01/2027 e 20/02/2027')
})

it('os centavos que sobram ficam na última parcela', () => {
  expect(texto(regra({ quantidadeParcelas: 3 }), '2026-01-05')).toBe(
    '3x de R$ 33,33 (a última de R$ 33,34), todo mês, de 20/01/2026 a 20/03/2026',
  )
})

it('arredonda a porcentagem como o backend: metade para cima', () => {
  const total = (valorUnico: number, percentual: number) =>
    preverComissao(regra({ tipoCalculo: 'PERCENTUAL', percentual }), { ...venda, valorUnico }, '2026-01-05')?.total
  expect(total(1200, 10)).toBe(120)
  expect(total(0.5, 5)).toBe(0.03)
  expect(total(100.5, 5)).toBe(5.03)
  expect(total(33.33, 12.3456)).toBe(4.11)
})

it('sem o valor usado na conta não há prévia', () => {
  expect(preverComissao(regra({ baseCalculo: 'ADESAO' }), venda, '2026-01-05')).toBeNull()
})
