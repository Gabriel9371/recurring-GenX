import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import type { Categoria, Produto, RegraComissao } from '../../api/types'
import { json, renderizar, simularApi, simularDialogo } from '../../test/api'
import { descreverCalculo, situacaoRegra } from './apresentacao'
import { lerPercentual } from './percentual'
import { ProdutoDetalhePage } from './ProdutoDetalhePage'
import { ProdutosPage } from './ProdutosPage'

beforeAll(simularDialogo)
afterEach(() => {
  vi.unstubAllGlobals()
})

const DIGITAL: Categoria = { id: 1, nome: 'Digital', descricao: null, ativo: true }
const ANTIGA: Categoria = { id: 2, nome: 'Antiga', descricao: null, ativo: false }

const PRODUTO: Produto = {
  id: 5,
  categoriaId: 1,
  categoriaNome: 'Digital',
  produtoPaiId: null,
  produtoPaiNome: null,
  nome: 'Hospedagem',
  descricao: null,
  modeloCobranca: 'RECORRENTE',
  precoPadraoUnico: null,
  precoPadraoAdesao: null,
  precoPadraoMensalidade: 50,
  ativo: true,
}

const REGRA: RegraComissao = {
  id: 9,
  produtoId: 5,
  nome: 'Padrão',
  descricao: null,
  baseCalculo: 'MENSALIDADE',
  tipoCalculo: 'PERCENTUAL',
  percentual: 12.5,
  valorFixo: null,
  quantidadeParcelas: 3,
  vigenciaInicio: '2026-01-01',
  vigenciaFim: null,
  recorrente: false,
  ativo: true,
  usada: false,
}

function abrir(rota: string, regras: RegraComissao[] = [], extras: Parameters<typeof simularApi>[0] = {}) {
  const api = simularApi({
    'GET /categorias': () => json([DIGITAL, ANTIGA]),
    'GET /produtos': () => json([PRODUTO]),
    'GET /produtos/5': () => json(PRODUTO),
    'GET /produtos/5/regras-comissao': () => json(regras),
    'POST /categorias': () => json(DIGITAL, 201),
    'POST /produtos': () => json(PRODUTO, 201),
    'PUT /produtos/5': () => json(PRODUTO),
    'POST /produtos/5/regras-comissao': () => json(REGRA, 201),
    'PUT /regras-comissao/9': () => json(REGRA),
    ...extras,
  })
  renderizar(
    <Routes>
      <Route path="/produtos" element={<ProdutosPage />} />
      <Route path="/produtos/:id" element={<ProdutoDetalhePage />} />
    </Routes>,
    rota,
  )
  return api
}

const campo = (nome: RegExp) => screen.getByLabelText(nome)
const clicar = (nome: string) => userEvent.click(screen.getByRole('button', { name: nome }))

describe('catálogo', () => {
  it('cadastra uma categoria', async () => {
    const api = abrir('/produtos')
    await screen.findByRole('heading', { name: 'Digital' })
    await clicar('Nova categoria')
    await clicar('Cadastrar categoria')
    expect(await screen.findByText('Informe o nome.')).toBeInTheDocument()

    await userEvent.type(campo(/^Nome/), ' Serviços ')
    await clicar('Cadastrar categoria')
    await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
    expect(api.enviados('POST')[0]).toEqual({ url: '/categorias', corpo: { nome: 'Serviços', descricao: null } })
  })

  it('cadastra um produto só com os preços do modelo e abre o detalhe', async () => {
    const api = abrir('/produtos')
    await screen.findByRole('heading', { name: 'Digital' })
    await clicar('Novo produto em Digital')
    const categoria = screen.getByRole('combobox', { name: /^Categoria/ })
    await waitFor(() => expect(categoria).toHaveDisplayValue('Digital'))
    // categoria inativa não pode ser escolhida
    expect(within(categoria).queryByRole('option', { name: 'Antiga' })).toBeNull()

    await userEvent.type(campo(/^Nome/), 'Hospedagem')
    await userEvent.type(campo(/^Preço padrão/), '999')
    await userEvent.click(screen.getByRole('radio', { name: 'Mensalidade' }))
    expect(screen.queryByLabelText(/^Preço padrão/)).toBeNull()
    await userEvent.type(campo(/^Mensalidade padrão/), '50,00')
    await clicar('Cadastrar produto')

    await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
    expect(api.enviados('POST')[0].corpo).toEqual({
      nome: 'Hospedagem',
      descricao: null,
      categoriaId: 1,
      produtoPaiId: null,
      modeloCobranca: 'RECORRENTE',
      precoPadraoUnico: null,
      precoPadraoAdesao: null,
      precoPadraoMensalidade: 50,
    })
    expect(await screen.findByRole('heading', { level: 1, name: 'Hospedagem' })).toBeInTheDocument()
  })

  it('confirma antes de inativar e mostra a recusa da API', async () => {
    const api = abrir('/produtos/5', [], {
      'POST /produtos/5/inativar': () => json({ status: 409, detail: 'Recusado', codigo: 'REGRA_NEGOCIO' }, 409),
    })
    await screen.findByRole('heading', { level: 1, name: 'Hospedagem' })
    await clicar('Mais ações')
    await clicar('Inativar produto')
    expect(api.enviados('POST')).toHaveLength(0)
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Inativar produto' }))
    expect(await screen.findByText('Recusado')).toBeInTheDocument()
  })
})

describe('regras de comissão', () => {
  it('avisa quando nenhuma regra vale hoje e cadastra uma', async () => {
    const api = abrir('/produtos/5')
    expect(await screen.findByText(/Nenhuma regra vale hoje/)).toBeInTheDocument()
    await clicar('Nova regra')
    // produto recorrente só aceita a mensalidade como base
    expect(within(campo(/^Calculada sobre/)).getAllByRole('option')).toHaveLength(1)

    await userEvent.type(campo(/^Nome/), 'Padrão')
    await userEvent.type(campo(/^Percentual/), '120')
    await clicar('Cadastrar regra')
    expect(await screen.findByText(/no máximo 100/)).toBeInTheDocument()

    await userEvent.clear(campo(/^Percentual/))
    await userEvent.type(campo(/^Percentual/), '12,5')
    await userEvent.clear(campo(/^Parcelas/))
    await userEvent.type(campo(/^Parcelas/), '3')
    await clicar('Cadastrar regra')
    await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
    expect(api.enviados('POST')[0].corpo).toMatchObject({
      nome: 'Padrão',
      baseCalculo: 'MENSALIDADE',
      tipoCalculo: 'PERCENTUAL',
      percentual: 12.5,
      valorFixo: null,
      quantidadeParcelas: 3,
      vigenciaFim: null,
    })
  })

  it('trocar para valor fixo não envia o percentual digitado', async () => {
    const api = abrir('/produtos/5')
    await screen.findByText(/Nenhuma regra vale hoje/)
    await clicar('Nova regra')
    await userEvent.type(campo(/^Nome/), 'Fixa')
    await userEvent.type(campo(/^Percentual/), 'abc')
    await userEvent.selectOptions(campo(/^Quanto você recebe/), 'VALOR_FIXO')
    await userEvent.type(campo(/^Valor da comissão/), '80')
    await clicar('Cadastrar regra')
    await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
    expect(api.enviados('POST')[0].corpo).toMatchObject({ tipoCalculo: 'VALOR_FIXO', percentual: null, valorFixo: 80 })
  })

  it('regra mensal vai sempre sobre a mensalidade em uma parcela', async () => {
    const api = abrir('/produtos/5')
    await screen.findByText(/Nenhuma regra vale hoje/)
    await clicar('Nova regra')
    await userEvent.type(campo(/^Nome/), 'Mensal')
    // valor inválido num campo que some não pode bloquear o envio
    await userEvent.clear(campo(/^Parcelas/))
    await userEvent.click(screen.getByRole('radio', { name: 'Todo mês' }))
    expect(screen.queryByLabelText(/^Parcelas/)).toBeNull()
    await userEvent.type(campo(/^Percentual/), '5')
    await clicar('Cadastrar regra')
    await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
    expect(api.enviados('POST')[0].corpo).toMatchObject({
      baseCalculo: 'MENSALIDADE',
      percentual: 5,
      quantidadeParcelas: 1,
      recorrente: true,
    })
  })

  it('regra usada só deixa editar nome, descrição e fim, e reenvia o cálculo intacto', async () => {
    const api = abrir('/produtos/5', [{ ...REGRA, usada: true }])
    await userEvent.click(await screen.findByRole('button', { name: 'Editar regra Padrão' }))
    expect(screen.getByText(/já gerou comissão/)).toBeInTheDocument()
    expect(screen.queryByLabelText(/^Percentual/)).toBeNull()

    await userEvent.type(campo(/^Vale até/), '2026-12-31')
    await clicar('Salvar alterações')
    await waitFor(() => expect(api.enviados('PUT')).toHaveLength(1))
    expect(api.enviados('PUT')[0].corpo).toEqual({
      nome: 'Padrão',
      descricao: null,
      baseCalculo: 'MENSALIDADE',
      tipoCalculo: 'PERCENTUAL',
      percentual: 12.5,
      valorFixo: null,
      quantidadeParcelas: 3,
      vigenciaInicio: '2026-01-01',
      vigenciaFim: '2026-12-31',
      recorrente: false,
    })
  })
})

it('descreve o cálculo e a situação da regra', () => {
  expect(descreverCalculo(REGRA)).toBe('12,5% da mensalidade em 3 parcelas')
  expect(descreverCalculo({ ...REGRA, tipoCalculo: 'VALOR_INTEGRAL', baseCalculo: 'VALOR_UNICO', quantidadeParcelas: 1 })).toBe(
    '100% do valor da venda em 1 parcela',
  )
  expect(descreverCalculo({ ...REGRA, percentual: 5, recorrente: true })).toBe('5% da mensalidade por mês')
  expect(situacaoRegra(REGRA, '2025-12-31').texto).toBe('Futura')
  expect(situacaoRegra(REGRA, '2026-01-01').texto).toBe('Em vigor')
  expect(situacaoRegra({ ...REGRA, vigenciaFim: '2026-06-30' }, '2026-07-01').texto).toBe('Encerrada')
  expect(situacaoRegra({ ...REGRA, ativo: false }, '2026-07-01').texto).toBe('Inativa')
})

it('lê percentuais no padrão brasileiro', () => {
  expect(lerPercentual('12,5')).toBe(12.5)
  expect(lerPercentual('10 %')).toBe(10)
  expect(lerPercentual(' ')).toBeNull()
  expect(lerPercentual('1,23456')).toBeNaN()
})
