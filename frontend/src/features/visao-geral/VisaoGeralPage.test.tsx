import { screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import type { Contrato } from '../../api/types'
import { hojeISO, somarDias } from '../../lib/format'
import { json, pagina, renderizar, simularApi } from '../../test/api'
import { VisaoGeralPage } from './VisaoGeralPage'

afterEach(() => {
  vi.unstubAllGlobals()
})

it('mostra a receita recorrente e os contratos para renovar', async () => {
  const limite = somarDias(hojeISO(), 30)
  const contrato = {
    id: 3,
    vendaId: 1,
    clienteId: 5,
    clienteNome: 'Ana',
    produtoId: 8,
    produtoNome: 'Sistema',
    status: 'ATIVO',
    dataInicio: '2026-01-01',
    dataFim: limite,
    valorMensalidade: 300,
    diaVencimento: 10,
  } as Contrato
  const api = simularApi({
    'GET /parcelas-comissao/resumo': () =>
      json({
        totalAReceber: 0,
        valorAtrasado: 0,
        parcelasAtrasadas: 0,
        proximaData: null,
        valorProximaData: 0,
        recebidoNoMes: 0,
      }),
    'GET /contratos/recorrencia': () => json({ contratosAtivos: 7, mensalidades: 2100, comissaoMensal: 105 }),
    'GET /contratos': (busca) => json(busca.has('dataFimAte') ? pagina([contrato], 6) : pagina([])),
    'GET /vendas': () => json(pagina([])),
  })
  renderizar(<VisaoGeralPage />)

  expect(await screen.findByText(/^R\$\s105,00$/)).toBeInTheDocument()
  expect(screen.getByText('7 contratos ativos')).toBeInTheDocument()
  expect(await screen.findByRole('link', { name: '#3 Sistema' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Ver todos' })).toHaveAttribute(
    'href',
    `/contratos?status=ATIVO&terminaAte=${limite}`,
  )
  expect(api.urls()).toContain(`/api/v1/contratos?status=ATIVO&dataFimAte=${limite}&pagina=0&tamanho=5`)
})
