import { expect, it } from 'vitest'
import { documentoValido, formatarDocumento } from './documento'

it('formata CPF e CNPJ e devolve o resto como veio', () => {
  expect(formatarDocumento('52998224725')).toBe('529.982.247-25')
  expect(formatarDocumento('11222333000181')).toBe('11.222.333/0001-81')
  expect(formatarDocumento('12abc34501de35')).toBe('12.ABC.345/01DE-35')
  expect(formatarDocumento('529.982.247-25')).toBe('529.982.247-25')
  expect(formatarDocumento('123')).toBe('123')
})

it.each([
  ['529.982.247-25', 'FISICA', true],
  ['11144477735', 'FISICA', true],
  ['529.982.247-26', 'FISICA', false],
  ['111.111.111-11', 'FISICA', false],
  ['5299822472', 'FISICA', false],
  ['11.222.333/0001-81', 'JURIDICA', true],
  ['11.222.333/0001-80', 'JURIDICA', false],
  // exemplo de CNPJ alfanumérico divulgado pela Receita Federal
  ['12.ABC.345/01DE-35', 'JURIDICA', true],
  ['12.ABC.345/01DE-36', 'JURIDICA', false],
  ['52998224725', 'JURIDICA', false],
] as const)('%s como %s: %s', (documento, tipo, valido) => {
  expect(documentoValido(documento, tipo)).toBe(valido)
})
