import { screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import type { Contrato } from '../../api/types'
import { hojeISO, somarDias } from '../../lib/format'
import { json, pagina, renderizar, simularApi } from '../../test/api'
import { VisaoGeralPage } from './VisaoGeralPage'

afterEach(() => {
  vi.unstubAllGlobals()
})

const CONTRATO = {
  id: 3,
  vendaId: 1,
  clienteId: 5,
  clienteNome: 'Ana',
  produtoId: 8,
  produtoNome: 'Sistema',
  status: 'ATIVO',
} as Contrato
const limite = somarDias(hojeISO(), 30)

function abrir(atrasadas: number, pendentes: Contrato[], terminando: number) {
  simularApi({
    'GET /parcelas-comissao/resumo': () =>
      json({
        totalAReceber: 0,
        valorAtrasado: atrasadas * 50,
        parcelasAtrasadas: atrasadas,
        proximaData: null,
        valorProximaData: 0,
        recebidoNoMes: 0,
      }),
    'GET /contratos/recorrencia': () => json({ contratosAtivos: 7, mensalidades: 2100, comissaoMensal: 105 }),
    'GET /contratos': (busca) =>
      json(
        busca.has('dataFimAte') ? pagina(terminando ? [CONTRATO] : [], terminando) : pagina(pendentes, pendentes.length),
      ),
    'GET /vendas': (busca) => json(busca.has('status') ? pagina([]) : pagina([{ id: 1 }], 4)),
  })
  renderizar(<VisaoGeralPage />)
}

it('começa pelas pendências, cada uma com o seu destino', async () => {
  abrir(2, [CONTRATO], 6)
  const destino = (nome: string) => screen.getByRole('link', { name: nome }).getAttribute('href')

  expect(await screen.findByText('2 comissões atrasadas')).toBeInTheDocument()
  expect(destino('Ver atrasadas')).toBe('/comissoes?situacao=ATRASADA')
  // um só contrato abre direto; vários levam à lista filtrada
  expect(await screen.findByText('1 contrato para ativar')).toBeInTheDocument()
  expect(destino('Abrir contrato')).toBe('/contratos/3')
  expect(await screen.findByText('6 contratos para renovar')).toBeInTheDocument()
  expect(destino('Ver contratos')).toBe(`/contratos?status=ATIVO&terminaAte=${limite}`)
  expect(await screen.findByText(/^R\$\s105,00$/)).toBeInTheDocument()
  expect(screen.getByText('7 contratos ativos')).toBeInTheDocument()
})

it('sem pendências, diz que está tudo em dia', async () => {
  abrir(0, [], 0)
  expect(await screen.findByText(/^Tudo em dia/)).toBeInTheDocument()
})

it('sem nenhuma venda, mostra os primeiros passos e destaca só o próximo', async () => {
  simularApi({
    'GET /vendas': () => json(pagina([])),
    'GET /clientes': () => json(pagina([])),
    'GET /produtos': () => json([{ id: 8, nome: 'TEF', ativo: true }]),
    'GET /produtos/8/regras-comissao': () => json([]),
  })
  renderizar(<VisaoGeralPage />)
  expect(await screen.findByText('1 de 4 prontos')).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Definir comissão' })).toHaveAttribute('href', '/produtos/8')
  expect(screen.queryByRole('link', { name: 'Cadastrar cliente' })).toBeNull()
})
