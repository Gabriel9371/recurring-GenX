import { describe, expect, it } from 'vitest'
import { ApiError } from '../../api/client'
import type { HistoricoContrato } from '../../api/types'
import { diaSeguinte } from '../../lib/format'
import { vigenciaEncerrada } from './acoes'
import { descreverEvento, descreverMotivo, descreverVigencia, listarMudancas } from './apresentacao'
import { explicarErroContrato } from './erros'

const REGISTRO: HistoricoContrato = {
  id: 1,
  contratoId: 5,
  renovacaoId: null,
  descricao: 'Alterado: valor_mensalidade',
  motivo: null,
  ocorridoEm: '2026-03-05T12:00:00Z',
  statusAnterior: 'ATIVO',
  statusNovo: 'ATIVO',
  valorMensalidadeAnterior: 100,
  valorMensalidadeNovo: 100,
  diaVencimentoAnterior: 10,
  diaVencimentoNovo: 10,
  dataInicioAnterior: '2026-01-01',
  dataInicioNovo: '2026-01-01',
  dataFimAnterior: '2026-12-31',
  dataFimNovo: '2026-12-31',
}

describe('histórico em linguagem de uso', () => {
  it('lista só o que mudou, inclusive a remoção de uma data', () => {
    const mudancas = listarMudancas({ ...REGISTRO, valorMensalidadeNovo: 120, dataFimNovo: null })
    expect(mudancas.map((m) => m.campo)).toEqual(['Mensalidade', 'Fim'])
    expect(mudancas[1]).toEqual({ campo: 'Fim', de: '31/12/2026', para: 'sem data' })
  })

  it('na criação, mostra os valores iniciais sem um "antes"', () => {
    const mudancas = listarMudancas({
      ...REGISTRO,
      statusAnterior: null,
      statusNovo: 'PENDENTE',
      valorMensalidadeAnterior: null,
      diaVencimentoAnterior: null,
      diaVencimentoNovo: null,
      dataInicioAnterior: null,
      dataInicioNovo: null,
      dataFimAnterior: null,
      dataFimNovo: null,
    })
    expect(mudancas).toEqual([
      { campo: 'Status', para: 'Falta ativar' },
      { campo: 'Mensalidade', para: expect.stringContaining('100,00') },
    ])
  })

  it.each([
    [{ statusAnterior: null, statusNovo: 'PENDENTE' }, 'Contrato criado'],
    [{ statusAnterior: 'PENDENTE', statusNovo: 'ATIVO' }, 'Contrato ativado'],
    [{ statusAnterior: 'SUSPENSO', statusNovo: 'ATIVO' }, 'Contrato reativado'],
    [{ statusNovo: 'SUSPENSO' }, 'Contrato suspenso'],
    [{ statusNovo: 'CANCELADO' }, 'Contrato cancelado'],
    [{}, 'Dados alterados'],
  ] as const)('nomeia o evento %j', (parte, nome) => {
    expect(descreverEvento({ ...REGISTRO, ...parte })).toBe(nome)
  })

  it('trata a renovação como evento próprio e omite o motivo automático', () => {
    const renovacao = { ...REGISTRO, renovacaoId: 9, motivo: 'Renovacao 2' }
    expect(descreverEvento(renovacao, 2)).toBe('Renovação 2')
    expect(descreverMotivo(renovacao)).toBeNull()
    expect(descreverMotivo({ ...renovacao, motivo: 'Reajuste anual' })).toBe('Reajuste anual')
  })
})

describe('vigência', () => {
  it('só considera encerrada a de contrato ativo com fim já passado', () => {
    const hoje = '2026-12-23'
    expect(vigenciaEncerrada({ status: 'ATIVO', dataFim: '2026-12-22' }, hoje)).toBe(true)
    expect(vigenciaEncerrada({ status: 'ATIVO', dataFim: hoje }, hoje)).toBe(false)
    expect(vigenciaEncerrada({ status: 'ATIVO', dataFim: null }, hoje)).toBe(false)
    expect(vigenciaEncerrada({ status: 'SUSPENSO', dataFim: '2026-12-22' }, hoje)).toBe(false)
  })

  it('descreve períodos completos e em aberto', () => {
    expect(descreverVigencia({ dataInicio: '2026-01-01', dataFim: '2026-12-31' })).toBe('01/01/2026 a 31/12/2026')
    expect(descreverVigencia({ dataInicio: '2026-01-01', dataFim: null })).toBe('Desde 01/01/2026')
    expect(descreverVigencia({ dataInicio: null, dataFim: null })).toBe('—')
  })

  it('calcula o dia seguinte em viradas de mês, de ano e em ano bissexto', () => {
    expect(diaSeguinte('2026-12-31')).toBe('2027-01-01')
    expect(diaSeguinte('2028-02-28')).toBe('2028-02-29')
  })
})

describe('explicarErroContrato', () => {
  it('reescreve recusas conhecidas e preserva status e código', () => {
    const erro = explicarErroContrato(new ApiError(409, 'Venda 3 já possui contrato', 'REGRA_NEGOCIO'), 'dataFim')
    expect(erro).toMatchObject({ status: 409, codigo: 'REGRA_NEGOCIO', message: expect.stringContaining('já tem um contrato') })
  })

  it('não supõe a causa de uma recusa genérica nem altera mensagens desconhecidas', () => {
    const generico = explicarErroContrato(
      new ApiError(409, 'Os dados informados violam uma regra de integridade.', 'VALIDACAO'),
      'dataFim',
    ) as ApiError
    expect(generico.message).toBe('A operação foi recusada porque os dados não atendem a uma regra do sistema.')
    expect((explicarErroContrato(new ApiError(0, 'Sem conexão'), 'dataFim') as ApiError).message).toBe('Sem conexão')
  })

  it('leva o erro de período para o campo de fim', () => {
    const erro = explicarErroContrato(
      new ApiError(400, 'Um ou mais campos sao invalidos', 'DADOS_INVALIDOS', [{ campo: 'periodoValido', mensagem: 'x' }]),
      'periodoFim',
    ) as ApiError
    expect(erro.erros).toEqual([{ campo: 'periodoFim', mensagem: 'Precisa ser igual ou posterior ao início.' }])
  })
})
