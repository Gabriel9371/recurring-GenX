import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, expect, it, vi } from 'vitest'
import { json, pagina, renderizar, simularApi } from '../../test/api'
import { VendasPage } from './VendasPage'

afterEach(() => {
  vi.unstubAllGlobals()
})

it('filtra por cliente e por produto, inclusive inativo', async () => {
  const api = simularApi({
    'GET /vendas': () => json(pagina([])),
    'GET /clientes': () => json(pagina([{ id: 5, nome: 'Ana' }])),
    'GET /produtos': () => json([{ id: 8, nome: 'TEF', ativo: false }]),
  })
  renderizar(<VendasPage />, '/vendas')

  await screen.findByRole('option', { name: 'Ana' })
  await userEvent.selectOptions(screen.getByLabelText('Cliente'), 'Ana')
  await screen.findByRole('option', { name: 'TEF (inativo)' })
  await userEvent.selectOptions(screen.getByLabelText('Produto'), 'TEF (inativo)')
  await waitFor(() =>
    expect(api.urls().some((u) => u.includes('clienteId=5') && u.includes('produtoId=8'))).toBe(true),
  )
  await userEvent.click(await screen.findByRole('button', { name: 'Limpar filtros' }))
  expect(await screen.findByText('Nenhuma venda registrada.')).toBeInTheDocument()
})
