import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import type { Produto, Venda } from '../../api/types'
import { json, pagina, renderizar, simularApi, simularDialogo } from '../../test/api'
import { PainelVenda } from './PainelVenda'

beforeAll(simularDialogo)
afterEach(() => {
  vi.unstubAllGlobals()
})

function produto(dados: Partial<Produto> & Pick<Produto, 'id' | 'nome' | 'modeloCobranca'>): Produto {
  return {
    categoriaId: 1,
    categoriaNome: 'Digital',
    produtoPaiId: null,
    produtoPaiNome: null,
    descricao: null,
    precoPadraoUnico: null,
    precoPadraoAdesao: null,
    precoPadraoMensalidade: null,
    ativo: true,
    ...dados,
  }
}

const PRODUTOS = [
  produto({ id: 1, nome: 'Site', modeloCobranca: 'UNICA', precoPadraoUnico: 1000 }),
  produto({ id: 2, nome: 'Loja', modeloCobranca: 'UNICA', precoPadraoUnico: 9000 }),
  produto({ id: 3, nome: 'Hospedagem', modeloCobranca: 'RECORRENTE', precoPadraoMensalidade: 50 }),
]

const VENDA: Venda = {
  id: 11,
  clienteId: 7,
  clienteNome: 'Ana Souza',
  produtoId: 1,
  produtoNome: 'Site',
  negociacaoId: 4,
  status: 'EM_NEGOCIACAO',
  valorUnico: 1500,
  valorAdesao: null,
  valorMensalidade: null,
  dataVenda: null,
  dataFechamento: null,
  dataCancelamento: null,
  motivoCancelamento: null,
  observacao: null,
  criadoEm: '2026-03-05T12:00:00Z',
  atualizadoEm: '2026-03-05T12:00:00Z',
}

const ana = { id: 7, nome: 'Ana Souza', documento: null, ativo: true }
const bia = { id: 8, nome: 'Bia Lima', documento: null, ativo: true }

function abrir(venda?: Venda) {
  const api = simularApi({
    'GET /produtos': () => json(PRODUTOS),
    'GET /clientes': (busca) => json(pagina(busca.get('busca') ? [bia] : [ana, bia])),
    'GET /negociacoes': () => json(pagina([{ id: 4, titulo: 'Pacote anual' }])),
    'POST /vendas': () => json(VENDA, 201),
    'PUT /vendas/11': () => json(VENDA),
  })
  renderizar(<PainelVenda aoFechar={vi.fn()} venda={venda} />)
  return api
}

const selecao = (nome: RegExp) => screen.getByRole('combobox', { name: nome })
const valor = (nome: RegExp) => screen.queryByRole('textbox', { name: nome })

describe('edição', () => {
  it('mostra o produto e a negociação da venda e os reenvia sem alteração', async () => {
    const api = abrir(VENDA)
    // antes de o catálogo chegar, o produto da venda já aparece
    expect(selecao(/^Produto/)).toHaveDisplayValue('Site')

    await screen.findByRole('option', { name: 'Pacote anual' })
    await screen.findByRole('option', { name: 'Site (Digital)' })
    expect(selecao(/^Produto/)).toHaveDisplayValue('Site (Digital)')
    expect(selecao(/^Negociação/)).toHaveDisplayValue('Pacote anual')

    await userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))
    await waitFor(() => expect(api.enviados('PUT')).toHaveLength(1))
    expect(api.enviados('PUT')[0].corpo).toMatchObject({ produtoId: 1, negociacaoId: 4, valorUnico: 1500 })
  })

  it('permite desvincular a negociação', async () => {
    const api = abrir(VENDA)
    await screen.findByRole('option', { name: 'Pacote anual' })
    await userEvent.selectOptions(selecao(/^Negociação/), 'Sem negociação vinculada')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))
    await waitFor(() => expect(api.enviados('PUT')).toHaveLength(1))
    expect(api.enviados('PUT')[0].corpo).toMatchObject({ negociacaoId: null })
  })

  it('mantém um produto inativado, que a API não lista', async () => {
    const api = abrir({ ...VENDA, produtoId: 99, produtoNome: 'Produto antigo' })
    await screen.findByRole('option', { name: 'Site (Digital)' })
    expect(selecao(/^Produto/)).toHaveDisplayValue('Produto antigo')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))
    await waitFor(() => expect(api.enviados('PUT')).toHaveLength(1))
    expect(api.enviados('PUT')[0].corpo).toMatchObject({ produtoId: 99 })
  })
})

describe('troca de produto', () => {
  it('atualiza o preço sugerido e limpa o que o novo modelo não usa', async () => {
    abrir()
    await screen.findByRole('option', { name: 'Site (Digital)' })
    await userEvent.selectOptions(selecao(/^Produto/), '1')
    expect(valor(/^Valor único/)).toHaveValue('1.000,00')

    await userEvent.selectOptions(selecao(/^Produto/), '2')
    expect(valor(/^Valor único/)).toHaveValue('9.000,00')

    await userEvent.selectOptions(selecao(/^Produto/), '3')
    expect(valor(/^Valor único/)).toBeNull()
    expect(valor(/^Mensalidade/)).toHaveValue('50,00')

    // o valor escondido foi mesmo limpo: ao voltar, vale a sugestão
    await userEvent.selectOptions(selecao(/^Produto/), '1')
    expect(valor(/^Valor único/)).toHaveValue('1.000,00')
  })

  it('mantém um valor negociado quando o novo produto usa o mesmo campo', async () => {
    abrir()
    await screen.findByRole('option', { name: 'Site (Digital)' })
    await userEvent.selectOptions(selecao(/^Produto/), '1')
    await userEvent.clear(valor(/^Valor único/)!)
    await userEvent.type(valor(/^Valor único/)!, '850,00')
    await userEvent.selectOptions(selecao(/^Produto/), '2')
    expect(valor(/^Valor único/)).toHaveValue('850,00')
  })
})

it('uma nova busca não apaga o cliente já escolhido', async () => {
  const api = abrir()
  await screen.findByRole('option', { name: 'Ana Souza' })
  await screen.findByRole('option', { name: 'Site (Digital)' })
  await userEvent.selectOptions(selecao(/^Cliente/), '7')
  await userEvent.selectOptions(selecao(/^Produto/), '1')

  await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar cliente' }), 'Bia')
  await waitFor(() => expect(api.urls().some((url) => url.includes('busca=Bia'))).toBe(true))
  await waitFor(() => expect(selecao(/^Cliente/)).toHaveDisplayValue('Ana Souza'))

  await userEvent.click(screen.getByRole('button', { name: 'Registrar venda' }))
  await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
  expect(api.enviados('POST')[0].corpo).toMatchObject({ clienteId: 7, produtoId: 1, valorUnico: 1000 })
})
