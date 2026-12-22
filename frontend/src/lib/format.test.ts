import { describe, expect, it } from 'vitest'
import { formatarData, formatarMoeda, hojeISO, lerMoeda, moedaParaCampo, textoOpcional, TRACO } from './format'

const semEspacoDuro = (s: string) => s.replace(/\u00a0/g, ' ')

describe('formatarMoeda', () => {
  it('formata em reais', () => {
    expect(semEspacoDuro(formatarMoeda(1500.5))).toBe('R$ 1.500,50')
  })
  it('usa traço para valor ausente', () => {
    expect(formatarMoeda(null)).toBe(TRACO)
    expect(formatarMoeda(undefined)).toBe(TRACO)
  })
})

describe('formatarData', () => {
  it('converte AAAA-MM-DD sem deslocamento de fuso', () => {
    expect(formatarData('2026-01-01')).toBe('01/01/2026')
  })
  it('usa traço para data ausente', () => {
    expect(formatarData(null)).toBe(TRACO)
  })
})

describe('hojeISO', () => {
  it('usa a data local', () => {
    expect(hojeISO(new Date(2026, 11, 5, 23, 59))).toBe('2026-12-05')
  })
})

describe('lerMoeda', () => {
  it.each([
    ['1.500,00', 1500],
    ['1500,5', 1500.5],
    ['1500.50', 1500.5],
    ['R$ 20', 20],
    ['1.500', 1500],
    ['0,01', 0.01],
  ])('lê %s', (texto, esperado) => {
    expect(lerMoeda(texto)).toBe(esperado)
  })

  it('devolve null para vazio', () => {
    expect(lerMoeda('')).toBeNull()
    expect(lerMoeda('   ')).toBeNull()
  })

  it.each(['abc', '10,123', '-5', '1,2,3'])('recusa %s', (texto) => {
    expect(lerMoeda(texto)).toBeNaN()
  })

  it('faz ida e volta com moedaParaCampo', () => {
    expect(lerMoeda(moedaParaCampo(12345.6))).toBe(12345.6)
  })
})

describe('textoOpcional', () => {
  it('converte espaços em null', () => {
    expect(textoOpcional('  ')).toBeNull()
    expect(textoOpcional(' a ')).toBe('a')
  })
})
