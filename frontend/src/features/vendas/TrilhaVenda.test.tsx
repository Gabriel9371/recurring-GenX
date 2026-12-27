import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { afterEach, beforeAll, expect, it, vi } from 'vitest'
import type { Contrato, RegraComissao, Venda } from '../../api/types'
import { json, renderizar, simularApi, simularDialogo } from '../../test/api'
import { VendaDetalhePage } from './VendaDetalhePage'

beforeAll(simularDialogo)
afterEach(() => {
  vi.unstubAllGlobals()
})

const VENDA = {
  id: 11,
  clienteId: 7,
  clienteNome: 'Ana',
  produtoId: 2,
  produtoNome: 'TEF Smart',
  negociacaoId: null,
  status: 'FECHADA',
  valorUnico: null,
  valorAdesao: null,
  valorMensalidade: 90,
  dataVenda: '2026-12-01',
  dataFechamento: '2026-12-01',
} as Venda

const REGRA = {
  id: 9,
  nome: 'Smart',
  baseCalculo: 'MENSALIDADE',
  tipoCalculo: 'VALOR_FIXO',
  valorFixo: 90,
  percentual: null,
  quantidadeParcelas: 2,
  vigenciaInicio: '2026-01-01',
  vigenciaFim: null,
  recorrente: false,
  ativo: true,
} as RegraComissao

const parcela = (id: number, dataPrevistaPagamento: string) => ({ id, numero: id, valor: 45, dataPrevistaPagamento })
const situacao = (id: number, saldoRestante: number) => () =>
  json({
    parcelaComissaoId: id,
    valorParcela: 45,
    valorRecebidoLiquido: 45 - saldoRestante,
    totalEstornado: 0,
    saldoRestante,
    situacao: saldoRestante ? 'EM_ABERTO' : 'QUITADA',
  })

interface Cenario {
  venda?: Partial<Venda>
  contrato?: Partial<Contrato>
  modelo?: string
  saldos?: [number, number]
  regra?: RegraComissao | null
  mensal?: boolean
}

function abrir({ venda, contrato, modelo = 'RECORRENTE', saldos = [45, 45], regra = REGRA, mensal = true }: Cenario) {
  const naoExiste = () => json({ detail: 'x' }, 404)
  const api = simularApi({
    'GET /vendas/11': () => json({ ...VENDA, ...venda }),
    'GET /vendas/11/comissao': () =>
      json({
        id: 1,
        vendaId: 11,
        regraAplicada: REGRA,
        valorBase: 90,
        valorTotal: 90,
        status: 'ATIVA',
        parcelas: [parcela(1, '2020-01-20'), parcela(2, '2099-02-20')],
      }),
    'GET /comissoes/1/recebimentos': () => json([]),
    'GET /vendas/11/comissoes-mensais': () => json([]),
    'GET /vendas/11/contrato': () => (contrato ? json({ id: 5, vendaId: 11, ...contrato }) : naoExiste()),
    'GET /produtos': () => json([{ id: 2, modeloCobranca: modelo, ativo: true }]),
    'GET /parcelas-comissao/1/situacao': situacao(1, saldos[0]),
    'GET /parcelas-comissao/2/situacao': situacao(2, saldos[1]),
    'GET /produtos/2/regra-comissao-vigente': () => (regra ? json(regra) : naoExiste()),
    'GET /produtos/2/regras-comissao': () => json(mensal ? [REGRA, { ...REGRA, id: 10, recorrente: true }] : [REGRA]),
    'POST /recebimentos': () => json({ id: 1 }, 201),
  })
  renderizar(
    <Routes>
      <Route path="/vendas/:id" element={<VendaDetalhePage />} />
    </Routes>,
    '/vendas/11',
  )
  return api
}

const etapaAtual = () => document.querySelector('[aria-current="step"]')?.textContent

it.each<[string, Cenario, RegExp, string | undefined]>([
  ['em negociação', { venda: { status: 'EM_NEGOCIACAO', dataFechamento: null } }, /fechar a venda/, 'Negociação'],
  ['sem contrato', {}, /criar o contrato/, 'Contrato ativo'],
  ['mensalidade sem comissão mensal', { mensal: false }, /^Recebimento para confirmar/, 'Recebendo comissão'],
  ['contrato pendente', { contrato: { status: 'PENDENTE' } }, /ativar o contrato/, 'Contrato ativo'],
  ['parcela vencida', { contrato: { status: 'ATIVO' } }, /^Recebimento para confirmar: R\$\s45,00/, 'Recebendo comissão'],
  ['parcela futura', { modelo: 'UNICA', saldos: [0, 45] }, /^Próximo recebimento: R\$\s45,00/, 'Recebendo comissão'],
  ['tudo recebido, contrato ativo', { contrato: { status: 'ATIVO' }, saldos: [0, 0] }, /^Tudo recebido/, 'Recebendo comissão'],
  ['tudo recebido, sem contrato', { modelo: 'UNICA', saldos: [0, 0] }, /^Nada a receber/, undefined],
])('indica o próximo passo: %s', async (_nome, cenario, titulo, etapa) => {
  abrir(cenario)
  expect(await screen.findByRole('heading', { name: titulo })).toBeInTheDocument()
  expect(etapaAtual()).toBe(etapa)
})

it('sem comissão mensal, o contrato continua disponível no menu', async () => {
  abrir({ mensal: false })
  await screen.findByRole('heading', { name: /^Recebimento para confirmar/ })
  await userEvent.click(screen.getByRole('button', { name: 'Mais ações' }))
  await userEvent.click(screen.getByRole('button', { name: 'Criar contrato' }))
  expect(screen.getByRole('dialog', { name: 'Criar contrato' })).toBeInTheDocument()
})

it('registra o recebimento da parcela mais antiga pela trilha', async () => {
  const api = abrir({ modelo: 'UNICA' })
  await userEvent.click(await screen.findByRole('button', { name: 'Já recebi' }))
  const painel = await screen.findByRole('dialog')
  await userEvent.type(screen.getByLabelText(/^Observação/), 'pix')
  await userEvent.click(within(painel).getByRole('button', { name: 'Registrar recebimento' }))
  await waitFor(() => expect(api.enviados('POST')).toHaveLength(1))
  expect(api.enviados('POST')[0].corpo).toMatchObject({ parcelaComissaoId: 1, valor: 45 })
})

it('mostra quanto vai receber antes de fechar', async () => {
  abrir({ venda: { status: 'EM_NEGOCIACAO', dataFechamento: null } })
  await userEvent.click(await screen.findByRole('button', { name: 'Fechar venda' }))
  expect(await screen.findByText(/^R\$\s90,00$/, { selector: 'p' })).toBeInTheDocument()
  expect(screen.getByText(/^2x de R\$\s45,00, em /)).toBeInTheDocument()
})

it('sem regra de comissão, leva ao cadastro do produto', async () => {
  abrir({ venda: { status: 'EM_NEGOCIACAO', dataFechamento: null }, regra: null })
  await userEvent.click(await screen.findByRole('button', { name: 'Fechar venda' }))
  expect(await screen.findByRole('link', { name: 'Cadastrar comissão de TEF Smart' })).toHaveAttribute('href', '/produtos/2')
})
