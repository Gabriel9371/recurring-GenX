import { fireEvent, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router'
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import type { Contrato, HistoricoContrato, StatusContrato, Venda } from '../../api/types'
import { hojeISO } from '../../lib/format'
import { json, pagina, renderizar, simularApi, simularDialogo } from '../../test/api'
import { ClienteDetalhePage } from '../clientes/ClienteDetalhePage'
import { VendaDetalhePage } from '../vendas/VendaDetalhePage'
import { ContratoDetalhePage } from './ContratoDetalhePage'
import { ContratosPage } from './ContratosPage'

beforeAll(simularDialogo)
afterEach(() => {
  vi.unstubAllGlobals()
})

const CONTRATO: Contrato = {
  id: 5,
  vendaId: 11,
  clienteId: 7,
  clienteNome: 'Ana Souza',
  produtoId: 2,
  produtoNome: 'Hospedagem gerenciada',
  status: 'ATIVO',
  dataInicio: '2098-01-01',
  dataFim: '2098-12-31',
  valorMensalidade: 100,
  diaVencimento: 10,
  observacao: 'Pagamento por boleto',
  criadoEm: '2026-03-05T12:00:00Z',
  atualizadoEm: '2026-03-05T12:00:00Z',
}

const HISTORICO: HistoricoContrato = {
  id: 1,
  contratoId: 5,
  renovacaoId: 9,
  descricao: 'Alterado: data_fim',
  motivo: 'Renovação 1',
  ocorridoEm: '2026-03-05T12:00:00Z',
  statusAnterior: 'ATIVO',
  statusNovo: 'ATIVO',
  valorMensalidadeAnterior: 100,
  valorMensalidadeNovo: 100,
  diaVencimentoAnterior: 10,
  diaVencimentoNovo: 10,
  dataInicioAnterior: null,
  dataInicioNovo: null,
  dataFimAnterior: '2097-12-31',
  dataFimNovo: '2098-12-31',
}

const RENOVACAO = {
  id: 9,
  contratoId: 5,
  numero: 1,
  dataRenovacao: '2026-03-05',
  periodoInicio: '2098-01-01',
  periodoFim: '2098-12-31',
  valorMensalidadeAnterior: 100,
  valorMensalidadeNovo: null,
  observacao: null,
  criadoEm: '2026-03-05T12:00:00Z',
}

const VENDA: Venda = {
  id: 11,
  clienteId: 7,
  clienteNome: 'Ana Souza',
  produtoId: 2,
  produtoNome: 'Hospedagem gerenciada',
  negociacaoId: null,
  status: 'FECHADA',
  valorUnico: null,
  valorAdesao: 300,
  valorMensalidade: 129.9,
  dataVenda: '2026-03-01',
  dataFechamento: '2026-03-02',
  dataCancelamento: null,
  motivoCancelamento: null,
  observacao: null,
  criadoEm: '2026-03-05T12:00:00Z',
  atualizadoEm: '2026-03-05T12:00:00Z',
}

type Rotas = Parameters<typeof simularApi>[0]

function abrirContrato(parte: Partial<Contrato> = {}, rotas: Rotas = {}) {
  const api = simularApi({
    'GET /contratos/5': () => json({ ...CONTRATO, ...parte }),
    'GET /contratos/5/renovacoes': () => json([]),
    'GET /contratos/5/historico': () => json(pagina([])),
    ...rotas,
  })
  renderizar(
    <Routes>
      <Route path="/contratos/:id" element={<ContratoDetalhePage />} />
    </Routes>,
    '/contratos/5',
  )
  return api
}

const clicar = async (nome: string, dentro: HTMLElement = document.body) =>
  userEvent.click(await within(dentro).findByRole('button', { name: nome }))

/** Ações menos usadas ficam em "Mais ações". */
const clicarNoMenu = async (nome: string) => {
  await clicar('Mais ações')
  await clicar(nome)
}

const definirData = (rotulo: string, valor: string) =>
  fireEvent.change(screen.getByLabelText(rotulo), { target: { value: valor } })

describe('ContratosPage', () => {
  it('lista os dados essenciais e filtra por cliente e status, voltando à primeira página', async () => {
    const api = simularApi({
      'GET /clientes': () => json(pagina([{ id: 7, nome: 'Ana Souza', ativo: true }])),
      'GET /contratos': () => json(pagina([CONTRATO, { ...CONTRATO, id: 6, dataFim: '2020-01-31', dataInicio: null }], 45)),
    })
    renderizar(<ContratosPage />, '/contratos?pagina=1')

    expect(await screen.findByRole('link', { name: /#5 Hospedagem/ })).toHaveAttribute('href', '/contratos/5')
    expect(screen.getAllByText('Dia 10')).toHaveLength(2)
    expect(screen.getByText('01/01/2098 a 31/12/2098')).toBeInTheDocument()
    expect(screen.getAllByText('Período encerrado')).toHaveLength(1)

    await clicar('Próxima')
    await userEvent.selectOptions(screen.getByLabelText('Cliente'), '7')
    await userEvent.selectOptions(screen.getByLabelText('Status'), 'SUSPENSO')
    await vi.waitFor(() =>
      expect(api.urls()).toContain('/api/v1/contratos?clienteId=7&status=SUSPENSO&pagina=0&tamanho=20'),
    )
  })

  it('distingue lista vazia de filtro sem resultado', async () => {
    simularApi({ 'GET /clientes': () => json(pagina([])), 'GET /contratos': () => json(pagina([])) })
    renderizar(<ContratosPage />, '/contratos?status=ATIVO')
    await clicar('Limpar filtros')
    expect(await screen.findByText('Nenhum contrato cadastrado.')).toBeInTheDocument()
  })
})

describe('ações por status', () => {
  it.each([
    ['PENDENTE', ['Editar', 'Ativar contrato'], ['Cancelar contrato']],
    ['ATIVO', ['Editar', 'Renovar contrato'], ['Suspender contrato', 'Cancelar contrato']],
    ['SUSPENSO', ['Editar', 'Reativar contrato'], ['Renovar contrato', 'Cancelar contrato']],
    ['CANCELADO', [], []],
  ] as [StatusContrato, string[], string[]][])('%s', async (status, visiveis, noMenu) => {
    abrirContrato({ status })
    await screen.findByText('Este contrato ainda não foi renovado.')
    const botoes = () => screen.queryAllByRole('button').filter((b) => b.textContent !== 'Mais ações ▾')
    expect(botoes().map((b) => b.textContent)).toEqual(visiveis)
    if (noMenu.length === 0) return
    await clicar('Mais ações')
    expect(screen.getAllByRole('listitem').map((i) => i.textContent)).toEqual(noMenu)
    await userEvent.keyboard('{Escape}')
    expect(screen.queryByRole('listitem')).not.toBeInTheDocument()
  })

  it.each([
    ['PENDENTE', 'Ativar contrato', 'ATIVO'],
    ['ATIVO', 'Suspender contrato', 'SUSPENSO'],
    ['SUSPENSO', 'Reativar contrato', 'ATIVO'],
    ['ATIVO', 'Cancelar contrato', 'CANCELADO'],
  ] as [StatusContrato, string, StatusContrato][])('de %s, "%s" só envia após confirmar', async (status, botao, novo) => {
    const api = abrirContrato(
      { status },
      { 'PUT /contratos/5/status': () => json({ ...CONTRATO, status: novo }) },
    )
    if (status === 'ATIVO') await clicarNoMenu(botao)
    else await clicar(botao)
    expect(api.enviados('PUT')).toHaveLength(0)
    const painel = screen.getByRole('dialog')
    await clicar(botao, painel)
    await vi.waitFor(() =>
      expect(api.enviados('PUT')).toEqual([{ url: '/contratos/5/status', corpo: { status: novo, motivo: null } }]),
    )
    await vi.waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('sem dia de vencimento, leva à edição e volta para a ativação', async () => {
    let dia: number | null = null
    const api = abrirContrato(
      {},
      {
        'GET /contratos/5': () => json({ ...CONTRATO, status: 'PENDENTE', diaVencimento: dia }),
        'PUT /contratos/5': () => {
          dia = 15
          return json({ ...CONTRATO, status: 'PENDENTE', diaVencimento: dia })
        },
      },
    )
    await clicar('Ativar contrato')
    await clicar('Informar dia de vencimento')
    await clicar('Salvar alterações')
    expect(await screen.findByText(/precisam do dia de vencimento/)).toBeInTheDocument()
    expect(api.enviados('PUT')).toHaveLength(0)

    await userEvent.type(screen.getByLabelText('Dia de vencimento'), '15')
    await clicar('Salvar alterações')
    const painel = await screen.findByRole('dialog', { name: 'Ativar contrato?' })
    expect(within(painel).getByText('Dia 15')).toBeInTheDocument()
    expect(within(painel).getByRole('button', { name: 'Ativar contrato' })).toBeEnabled()
  })
})

describe('detalhe', () => {
  it('mostra dados, renovação e histórico sem nomes internos', async () => {
    abrirContrato(
      {},
      {
        'GET /contratos/5/renovacoes': () => json([RENOVACAO]),
        'GET /contratos/5/historico': () => json(pagina([HISTORICO], 21)),
      },
    )
    expect(await screen.findByRole('link', { name: 'Venda #11' })).toHaveAttribute('href', '/vendas/11')
    expect(screen.getByText('Pagamento por boleto')).toBeInTheDocument()
    const historico = await screen.findByRole('table', { name: 'Histórico de alterações' })
    expect(await within(historico).findByText('Renovação 1')).toBeInTheDocument()
    expect(within(historico).getByText('31/12/2097 → 31/12/2098')).toBeInTheDocument()
    expect(document.body.textContent).not.toMatch(/data_fim|Renovacao/)
    expect(within(screen.getByRole('table', { name: 'Renovações' })).getByText(/mantida/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Próxima' })).toBeEnabled()
  })

  it('avisa que o período terminou sem mudar o status', async () => {
    const api = abrirContrato({ dataFim: '2020-01-31' })
    expect(await screen.findByText('O período deste contrato terminou em 31/01/2020')).toBeInTheDocument()
    expect(screen.getByText('Ativo')).toBeInTheDocument()
    expect(api.enviados('PUT')).toHaveLength(0)
  })

  it('mostra o erro quando o contrato não existe', async () => {
    abrirContrato({}, { 'GET /contratos/5': () => json({ detail: 'Registro não encontrado: Contrato 5' }, 404) })
    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })
})

describe('edição', () => {
  it('reenvia os dados não alterados, para a API não os apagar', async () => {
    const api = abrirContrato({}, { 'PUT /contratos/5': () => json(CONTRATO) })
    await clicar('Editar')
    await userEvent.clear(screen.getByLabelText(/^Mensalidade/))
    await userEvent.type(screen.getByLabelText(/^Mensalidade/), '1.250,50')
    await clicar('Salvar alterações')
    await vi.waitFor(() =>
      expect(api.enviados('PUT')[0]?.corpo).toEqual({
        dataInicio: '2098-01-01',
        dataFim: '2098-12-31',
        valorMensalidade: 1250.5,
        diaVencimento: 10,
        observacao: 'Pagamento por boleto',
        motivo: null,
      }),
    )
  })

  it('valida dia e período antes de enviar', async () => {
    const api = abrirContrato()
    await clicar('Editar')
    await userEvent.clear(screen.getByLabelText('Dia de vencimento'))
    await userEvent.type(screen.getByLabelText('Dia de vencimento'), '32')
    definirData('Fim do contrato (opcional)', '2097-01-01')
    await clicar('Salvar alterações')
    expect(await screen.findByText('Informe um dia de 1 a 31.')).toBeInTheDocument()
    expect(screen.getByText('Precisa ser igual ou posterior ao início.')).toBeInTheDocument()
    expect(api.enviados('PUT')).toHaveLength(0)
  })

  it('mantém o que foi digitado quando a API recusa', async () => {
    abrirContrato(
      {},
      {
        'PUT /contratos/5': () =>
          json({ detail: 'Os dados informados violam uma regra de integridade.', codigo: 'VALIDACAO' }, 409),
      },
    )
    await clicar('Editar')
    await userEvent.type(screen.getByLabelText(/Motivo da alteração/), 'Acordo')
    await clicar('Salvar alterações')
    expect(await screen.findByRole('alert')).toHaveTextContent('não atendem a uma regra do sistema')
    expect(screen.getByLabelText(/Motivo da alteração/)).toHaveValue('Acordo')
  })
})

describe('renovação', () => {
  const rotas: Rotas = { 'POST /renovacoes': () => json(RENOVACAO, 201) }

  it('sugere o dia seguinte e não aceita fim em branco como escolha', async () => {
    const api = abrirContrato({}, rotas)
    await clicar('Renovar contrato')
    expect(screen.getByLabelText('Início do novo período')).toHaveValue('2099-01-01')
    await clicar('Registrar renovação')
    expect(await screen.findByText(/Informe a data ou escolha/)).toBeInTheDocument()
    expect(api.enviados('POST')).toHaveLength(0)

    definirData('Nova data de fim', '2099-12-31')
    await clicar('Registrar renovação')
    await vi.waitFor(() =>
      expect(api.enviados('POST')).toEqual([
        {
          url: '/renovacoes',
          corpo: {
            contratoId: 5,
            dataRenovacao: hojeISO(),
            periodoInicio: '2099-01-01',
            periodoFim: '2099-12-31',
            valorMensalidadeNovo: null,
            observacao: null,
            motivo: null,
          },
        },
      ]),
    )
  })

  it('avisa antes de remover o fim atual e envia o reajuste', async () => {
    const api = abrirContrato({}, rotas)
    await clicar('Renovar contrato')
    await userEvent.click(screen.getByLabelText('Deixar sem data de fim'))
    expect(screen.getByText('A data de fim atual será removida')).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText(/^Nova mensalidade/), '120')
    const resultado = screen.getByRole('region', { name: 'Depois da renovação' })
    expect(resultado).toHaveTextContent('De 31/12/2098 para sem data de fim')
    expect(resultado).toHaveTextContent(/De R\$\s100,00 para R\$\s120,00/)
    await clicar('Registrar renovação')
    await vi.waitFor(() =>
      expect(api.enviados('POST')[0]?.corpo).toMatchObject({ periodoFim: null, valorMensalidadeNovo: 120 }),
    )
  })

  it('sem fim atual, não inventa o início do período', async () => {
    abrirContrato({ dataFim: null }, rotas)
    await clicar('Renovar contrato')
    expect(screen.getByLabelText('Início do novo período')).toHaveValue('')
  })
})

describe('integração com vendas', () => {
  function abrirVenda(venda: Partial<Venda>, contrato: Contrato | null, modeloCobranca = 'RECORRENTE', rotas: Rotas = {}) {
    const naoExiste = () => json({ detail: 'nao encontrado' }, 404)
    const api = simularApi({
      'GET /vendas/11': () => json({ ...VENDA, ...venda }),
      'GET /vendas/11/comissao': naoExiste,
      'GET /vendas/11/comissoes-mensais': () => json([]),
      'GET /produtos/2/regras-comissao': () => json([{ id: 1, recorrente: true, ativo: true }]),
      'GET /vendas/11/contrato': () => (contrato ? json(contrato) : naoExiste()),
      'GET /produtos': () => json([{ id: 2, nome: 'Hospedagem gerenciada', modeloCobranca, ativo: true }]),
      ...rotas,
    })
    renderizar(
      <Routes>
        <Route path="/vendas/:id" element={<VendaDetalhePage />} />
        <Route path="/contratos/:id" element={<p>Tela do contrato</p>} />
      </Routes>,
      '/vendas/11',
    )
    return api
  }

  it('cria o contrato com a mensalidade sugerida e abre o detalhe', async () => {
    const api = abrirVenda({}, null, 'RECORRENTE', { 'POST /contratos': () => json({ ...CONTRATO, status: 'PENDENTE' }, 201) })
    await clicar('Criar contrato')
    const painel = screen.getByRole('dialog')
    expect(within(painel).getByLabelText(/^Mensalidade/)).toHaveValue('129,90')
    await clicar('Criar contrato', painel)
    expect(await screen.findByText('Tela do contrato')).toBeInTheDocument()
    expect(api.enviados('POST')[0]).toMatchObject({
      url: '/contratos',
      corpo: { vendaId: 11, valorMensalidade: 129.9, diaVencimento: null, dataInicio: null, dataFim: null },
    })
  })

  it('explica a recusa de um segundo contrato', async () => {
    abrirVenda({}, null, 'RECORRENTE', {
      'POST /contratos': () => json({ detail: 'Venda 11 já possui contrato', codigo: 'REGRA_NEGOCIO' }, 409),
    })
    await clicar('Criar contrato')
    await clicar('Criar contrato', screen.getByRole('dialog'))
    expect(await screen.findByRole('alert')).toHaveTextContent('Esta venda já tem um contrato')
  })

  it.each([
    ['pagamento único', { valorUnico: 100 }, 'UNICA', /Nada a receber no momento/],
    ['venda cancelada', { status: 'CANCELADA' as const, dataCancelamento: '2026-04-01' }, 'RECORRENTE', /Venda cancelada em/],
  ])('não oferece a criação: %s', async (_nome, venda, modelo, texto) => {
    abrirVenda(venda, null, modelo)
    expect(await screen.findByText(texto)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Criar contrato' })).not.toBeInTheDocument()
    expect(screen.queryByText('Contrato ativo')).not.toBeInTheDocument()
  })

  it('liga ao contrato e só avisa sobre ele no cancelamento quando não está cancelado', async () => {
    abrirVenda({}, CONTRATO)
    expect(await screen.findByRole('link', { name: 'Abrir contrato' })).toHaveAttribute('href', '/contratos/5')
    await clicarNoMenu('Cancelar venda')
    expect(screen.getByRole('dialog')).toHaveTextContent('tem um contrato não cancelado')
  })

  it('com contrato já cancelado, não atribui a ele o impedimento', async () => {
    abrirVenda({}, { ...CONTRATO, status: 'CANCELADO' })
    await screen.findByRole('link', { name: 'Abrir contrato' })
    await clicarNoMenu('Cancelar venda')
    expect(screen.getByRole('dialog')).not.toHaveTextContent('contrato não cancelado')
  })
})

describe('integração com clientes', () => {
  it('lista os contratos do cliente e leva à lista filtrada', async () => {
    const api = simularApi({
      'GET /clientes/7': () => json({ id: 7, nome: 'Ana Souza', tipoPessoa: 'FISICA', ativo: true }),
      'GET /negociacoes': () => json(pagina([])),
      'GET /vendas': () => json(pagina([])),
      'GET /contratos': () => json(pagina([CONTRATO])),
    })
    renderizar(
      <Routes>
        <Route path="/clientes/:id" element={<ClienteDetalhePage />} />
      </Routes>,
      '/clientes/7',
    )
    expect(await screen.findByRole('link', { name: /#5 Hospedagem/ })).toHaveAttribute('href', '/contratos/5')
    expect(screen.getByRole('link', { name: 'Ver na lista de contratos' })).toHaveAttribute('href', '/contratos?clienteId=7')
    expect(api.urls()).toContain('/api/v1/contratos?clienteId=7&pagina=0&tamanho=10')
  })
})
