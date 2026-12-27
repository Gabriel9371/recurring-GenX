import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeAll, expect, it, vi } from 'vitest'
import type { ParcelaCarteira, ResumoFinanceiro } from '../../api/types'
import { json, pagina, renderizar, simularApi, simularDialogo } from '../../test/api'
import { ComissoesPage } from './ComissoesPage'
import { ResumoComissoes } from './ResumoComissoes'

beforeAll(simularDialogo)
afterEach(() => {
  vi.unstubAllGlobals()
})

const parcela = (dados: Partial<ParcelaCarteira>): ParcelaCarteira => ({
  parcelaId: 1,
  comissaoId: 1,
  vendaId: 11,
  clienteId: 5,
  clienteNome: 'Ana',
  produtoNome: 'Sistema',
  numero: 1,
  totalParcelas: 2,
  mensal: false,
  dataPrevista: '2026-03-20',
  valor: 500,
  valorRecebido: 200,
  saldo: 300,
  situacao: 'PARCIALMENTE_RECEBIDA',
  atrasada: true,
  ...dados,
})

const PARCELAS = [
  parcela({}),
  parcela({ parcelaId: 2, numero: 1, totalParcelas: 1, mensal: true, valor: 10, valorRecebido: 0, saldo: 10, situacao: 'EM_ABERTO', atrasada: false }),
  parcela({ parcelaId: 3, numero: 2, valorRecebido: 500, saldo: 0, situacao: 'QUITADA', atrasada: false }),
]

function abrir(parcelas: ParcelaCarteira[], rota = '/comissoes') {
  const api = simularApi({
    'GET /parcelas-comissao': () => json(pagina(parcelas)),
    'GET /parcelas-comissao/totais': () => json({ valor: 1010, valorRecebido: 700, saldo: 310 }),
    'GET /clientes': () => json(pagina([{ id: 5, nome: 'Ana' }])),
    'GET /parcelas-comissao/1/situacao': () =>
      json({
        parcelaComissaoId: 1,
        comissaoId: 1,
        numero: 1,
        valorParcela: 500,
        totalRecebido: 200,
        totalEstornado: 0,
        valorRecebidoLiquido: 200,
        saldoRestante: 300,
        situacao: 'PARCIALMENTE_RECEBIDA',
      }),
    'POST /recebimentos': () => json({ id: 1 }, 201),
  })
  renderizar(<ComissoesPage />, rota)
  /** Última pesquisa da listagem. */
  const pesquisa = () =>
    new URL(api.urls().findLast((u) => u.startsWith('/api/v1/parcelas-comissao?'))!, 'http://local').searchParams
  return { ...api, pesquisa }
}

it('mostra o que falta receber, com totais e a situação de cada parcela', async () => {
  const api = abrir(PARCELAS)
  const linhas = (await screen.findAllByRole('row')).slice(1)
  expect(api.pesquisa().get('situacao')).toBe('A_RECEBER')
  expect(await screen.findByText(/^R\$\s310,00$/)).toBeInTheDocument()
  expect(within(linhas[0]).getByText('Atrasada')).toBeInTheDocument()
  expect(within(linhas[0]).getByText('1 de 2')).toBeInTheDocument()
  expect(within(linhas[1]).getByText('Mensal')).toBeInTheDocument()
  expect(within(linhas[1]).getByText('A receber')).toBeInTheDocument()
  expect(within(linhas[2]).queryByRole('button')).toBeNull()
})

it('filtra por situação e período, na lista e nos totais', async () => {
  const api = abrir(PARCELAS, '/comissoes?pagina=2')
  await screen.findAllByRole('row')
  await userEvent.selectOptions(screen.getByLabelText('Situação'), 'Todas')
  await waitFor(() => expect(api.pesquisa().has('situacao')).toBe(false))
  expect(api.pesquisa().get('pagina')).toBe('0')
  await userEvent.selectOptions(screen.getByLabelText('Situação'), 'Recebidas')
  await userEvent.type(screen.getByLabelText('Previstas a partir de'), '2026-03-01')
  await waitFor(() => expect(api.pesquisa().get('dataPrevistaDe')).toBe('2026-03-01'))
  expect(api.urls()).toContain('/api/v1/parcelas-comissao/totais?situacao=RECEBIDA&dataPrevistaDe=2026-03-01')
})

it('registra o recebimento direto da lista e recarrega', async () => {
  const api = abrir(PARCELAS)
  await userEvent.click(await screen.findByRole('button', { name: 'Receber parcela 1 de 2 de 20/03/2026, venda 11' }))
  expect(await screen.findByRole('textbox', { name: 'Valor recebido' })).toHaveValue('300,00')
  const antes = api.urls().length
  await userEvent.click(screen.getByRole('button', { name: 'Registrar recebimento' }))
  await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
  expect(api.enviados('POST')[0].corpo).toMatchObject({ parcelaComissaoId: 1, valor: 300 })
  await waitFor(() =>
    expect(api.urls().slice(antes)).toEqual(
      expect.arrayContaining([
        expect.stringContaining('/parcelas-comissao?'),
        expect.stringContaining('/parcelas-comissao/totais'),
      ]),
    ),
  )
})

it('explica a lista vazia, com e sem filtro', async () => {
  abrir([], '/comissoes?situacao=ATRASADA')
  await userEvent.click(await screen.findByRole('button', { name: 'Limpar filtros' }))
  expect(await screen.findByText('Nada a receber.')).toBeInTheDocument()
})

it.each<[Partial<ResumoFinanceiro>, string, boolean]>([
  [{}, 'previsto para 20/01/2027', true],
  [{ parcelasAtrasadas: 0, valorAtrasado: 0, proximaData: null, valorProximaData: 0 }, 'nada previsto', false],
])('resume as comissões na visão geral', async (dados, previsao, comAtraso) => {
  simularApi({
    'GET /parcelas-comissao/resumo': () =>
      json({
        totalAReceber: 900,
        valorAtrasado: 300,
        parcelasAtrasadas: 2,
        proximaData: '2027-01-20',
        valorProximaData: 600,
        recebidoNoMes: 150,
        ...dados,
      }),
  })
  renderizar(<ResumoComissoes />)
  expect(await screen.findByText(previsao)).toBeInTheDocument()
  expect(screen.getByText(/^R\$\s900,00$/)).toBeInTheDocument()
  const link = screen.queryByRole('link', { name: '2 parcelas' })
  if (comAtraso) expect(link).toHaveAttribute('href', '/comissoes?situacao=ATRASADA')
  else expect(link).toBeNull()
})
