import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeAll, expect, it, vi } from 'vitest'
import type { ComissaoMensal, Venda } from '../../api/types'
import { json, renderizar, simularApi, simularDialogo } from '../../test/api'
import { SecaoComissoesMensais } from './SecaoComissoesMensais'

beforeAll(simularDialogo)
afterEach(() => {
  vi.unstubAllGlobals()
})

const mes = (dados: Partial<ComissaoMensal>): ComissaoMensal => ({
  comissaoId: 1,
  parcelaId: 10,
  dataPrevista: '2026-04-20',
  valorBase: 200,
  valor: 10,
  valorRecebido: 0,
  status: 'ATIVA',
  ...dados,
})

const MESES = [
  mes({}),
  mes({ comissaoId: 2, parcelaId: 20, dataPrevista: '2026-03-20', valorRecebido: 4 }),
  mes({ comissaoId: 3, parcelaId: 30, dataPrevista: '2026-02-20', valorRecebido: 10 }),
  mes({ comissaoId: 4, parcelaId: 40, dataPrevista: '2026-01-20', status: 'CANCELADA' }),
]

function abrir(meses: ComissaoMensal[]) {
  const api = simularApi({
    'GET /vendas/11/comissoes-mensais': () => json(meses),
    'GET /parcelas-comissao/20/situacao': () =>
      json({
        parcelaComissaoId: 20,
        comissaoId: 2,
        numero: 1,
        valorParcela: 10,
        totalRecebido: 4,
        totalEstornado: 0,
        valorRecebidoLiquido: 4,
        saldoRestante: 6,
        situacao: 'PARCIALMENTE_RECEBIDA',
      }),
    'POST /recebimentos': () => json({ id: 1 }, 201),
    'POST /comissoes/1/cancelar': () => json({ id: 1 }),
  })
  renderizar(<SecaoComissoesMensais venda={{ id: 11 } as Venda} />)
  return api
}

it('mostra cada mês com a situação e só as ações que cabem', async () => {
  abrir(MESES)
  const linhas = (await screen.findAllByRole('row')).slice(1)
  expect(linhas.map((l) => l.textContent)).toEqual([
    expect.stringContaining('Em aberto'),
    expect.stringContaining('Parcialmente recebida'),
    expect.stringContaining('Quitada'),
    expect.stringContaining('Cancelada'),
  ])
  const botoes = (linha: HTMLElement) => within(linha).getAllByRole('button').map((b) => b.textContent)
  expect(linhas.map(botoes)).toEqual([
    ['Receber', 'Recebimentos', 'Cancelar'],
    ['Receber', 'Recebimentos'],
    ['Recebimentos'],
    ['Recebimentos'],
  ])
})

it('registra o recebimento do mês sugerindo o saldo', async () => {
  const api = abrir(MESES)
  await userEvent.click(await screen.findByRole('button', { name: 'Registrar recebimento de 20/03/2026' }))
  expect(await screen.findByRole('textbox', { name: 'Valor recebido' })).toHaveValue('6,00')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar recebimento' }))
  await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
  expect(api.enviados('POST')[0]).toMatchObject({ url: '/recebimentos', corpo: { parcelaComissaoId: 20, valor: 6 } })
})

it('cancela só o mês escolhido', async () => {
  const api = abrir(MESES)
  await userEvent.click(await screen.findByRole('button', { name: 'Cancelar comissão de 20/04/2026' }))
  await userEvent.type(screen.getByRole('textbox', { name: /Motivo/ }), 'Não paga')
  await userEvent.click(screen.getByRole('button', { name: 'Cancelar comissão' }))
  await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
  expect(api.enviados('POST')[0].url).toBe('/comissoes/1/cancelar')
})

it('explica quando ainda não há nenhum mês', async () => {
  abrir([])
  expect(await screen.findByText(/Nenhuma comissão mensal/)).toBeInTheDocument()
})
