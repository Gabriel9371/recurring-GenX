import { QueryClientProvider } from '@tanstack/react-query'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { ReactNode } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import type { Negociacao, Venda } from '../../api/types'
import { criarQueryClient } from '../../app/queryClient'
import { AvisosProvider } from '../../components/Avisos'
import { hojeISO } from '../../lib/format'
import { NegociacaoDetalhePage } from './NegociacaoDetalhePage'
import { NegociacoesPage } from './NegociacoesPage'
import { PainelNegociacao } from './PainelNegociacao'

beforeAll(() => {
  // jsdom não implementa <dialog>.showModal
  HTMLDialogElement.prototype.showModal ??= function (this: HTMLDialogElement) {
    this.setAttribute('open', '')
  }
  HTMLDialogElement.prototype.close ??= function (this: HTMLDialogElement) {
    this.removeAttribute('open')
  }
})

afterEach(() => {
  vi.unstubAllGlobals()
})

const NEGOCIACAO: Negociacao = {
  id: 3,
  clienteId: 7,
  clienteNome: 'Ana Souza',
  titulo: 'Renovação anual',
  descricao: null,
  dataInicio: '2026-03-05',
  criadoEm: '2026-03-05T12:00:00Z',
  atualizadoEm: '2026-03-05T12:00:00Z',
}

const VENDA: Venda = {
  id: 11,
  clienteId: 7,
  clienteNome: 'Ana Souza',
  produtoId: 1,
  produtoNome: 'Site institucional',
  negociacaoId: null,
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
const bia = { id: 8, nome: 'Bia Lima', documento: null, ativo: false }

function pagina<T>(conteudo: T[], totalElementos = conteudo.length) {
  return { conteudo, pagina: 0, tamanho: 20, totalElementos, totalPaginas: Math.ceil(totalElementos / 20) }
}

function json(corpo: unknown, status = 200) {
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { 'content-type': status >= 400 ? 'application/problem+json' : 'application/json' },
  })
}

/** Responde pela chave "MÉTODO /caminho" (sem query); a função recebe os parâmetros. */
type Rotas = Record<string, (busca: URLSearchParams) => Response>

function simularApi(rotas: Rotas) {
  const fetchFalso = vi.fn(async (url: string, init?: RequestInit) => {
    const { pathname, searchParams } = new URL(url, 'http://local')
    const chave = `${init?.method ?? 'GET'} ${pathname.replace('/api/v1', '')}`
    const rota = rotas[chave]
    if (!rota) throw new Error(`Chamada não prevista: ${chave}`)
    return rota(searchParams)
  })
  vi.stubGlobal('fetch', fetchFalso)
  return {
    chamadas: (metodo: string) => fetchFalso.mock.calls.filter(([, init]) => (init?.method ?? 'GET') === metodo),
  }
}

function renderizar(conteudo: ReactNode, rota = '/') {
  render(
    <QueryClientProvider client={criarQueryClient()}>
      <AvisosProvider>
        <MemoryRouter initialEntries={[rota]}>{conteudo}</MemoryRouter>
      </AvisosProvider>
    </QueryClientProvider>,
  )
}

describe('PainelNegociacao', () => {
  it('valida cliente e título antes de chamar a API', async () => {
    const api = simularApi({ 'GET /clientes': () => json(pagina([ana])) })
    renderizar(<PainelNegociacao aoFechar={vi.fn()} />)

    await userEvent.click(screen.getByRole('button', { name: 'Criar negociação' }))

    expect(await screen.findByText('Escolha o cliente.')).toBeInTheDocument()
    expect(screen.getByText('Informe o título.')).toBeInTheDocument()
    expect(api.chamadas('POST')).toHaveLength(0)
  })

  it('cria com o cliente escolhido, mesmo depois de a busca mudar', async () => {
    const api = simularApi({
      'GET /clientes': (busca) => json(pagina(busca.get('busca') ? [ana] : [ana, bia])),
      'POST /negociacoes': () => json(NEGOCIACAO, 201),
    })
    const aoSalvar = vi.fn()
    renderizar(<PainelNegociacao aoFechar={vi.fn()} aoSalvar={aoSalvar} />)

    // a API aceita clientes inativos: a opção aparece, identificada
    await screen.findByRole('option', { name: 'Bia Lima (inativo)' })
    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Cliente' }), '8')
    await userEvent.type(screen.getByLabelText('Buscar cliente'), 'ana')
    await vi.waitFor(() => expect(api.chamadas('GET')).toHaveLength(2))
    expect(screen.getByRole('combobox', { name: 'Cliente' })).toHaveValue('8')

    await userEvent.type(screen.getByLabelText('Título'), '  Renovação anual ')
    await userEvent.click(screen.getByRole('button', { name: 'Criar negociação' }))

    await vi.waitFor(() => expect(aoSalvar).toHaveBeenCalledWith(NEGOCIACAO))
    expect(JSON.parse(api.chamadas('POST')[0][1]!.body as string)).toEqual({
      clienteId: 8,
      titulo: 'Renovação anual',
      descricao: null,
      dataInicio: hojeISO(),
    })
  })

  it('na edição, trava o cliente e não o envia', async () => {
    const api = simularApi({ 'PUT /negociacoes/3': () => json(NEGOCIACAO) })
    const aoFechar = vi.fn()
    renderizar(<PainelNegociacao aoFechar={aoFechar} negociacao={NEGOCIACAO} />)

    expect(screen.getByLabelText('Cliente')).toBeDisabled()
    await userEvent.clear(screen.getByLabelText('Título'))
    await userEvent.type(screen.getByLabelText('Título'), 'Novo título')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    await vi.waitFor(() => expect(aoFechar).toHaveBeenCalled())
    expect(JSON.parse(api.chamadas('PUT')[0][1]!.body as string)).toEqual({
      titulo: 'Novo título',
      descricao: null,
      dataInicio: '2026-03-05',
    })
  })

  it('mostra no campo o erro de validação (400) devolvido pela API', async () => {
    simularApi({
      'PUT /negociacoes/3': () =>
        json(
          {
            status: 400,
            detail: 'Um ou mais campos sao invalidos',
            codigo: 'DADOS_INVALIDOS',
            erros: [{ campo: 'titulo', mensagem: 'não deve estar em branco' }],
          },
          400,
        ),
    })
    renderizar(<PainelNegociacao aoFechar={vi.fn()} negociacao={NEGOCIACAO} />)

    await userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    expect(await screen.findByText('não deve estar em branco')).toBeInTheDocument()
    expect(screen.getByLabelText('Título')).toHaveAttribute('aria-invalid', 'true')
  })
})

describe('NegociacoesPage', () => {
  it('lista com links e total de vendas, e filtra por título e cliente na API', async () => {
    const api = simularApi({
      'GET /clientes': () => json(pagina([ana, bia])),
      'GET /negociacoes': () => json(pagina([NEGOCIACAO], 21)),
      'GET /vendas': () => json(pagina([VENDA], 2)),
    })
    renderizar(<NegociacoesPage />, '/negociacoes?pagina=1')

    expect(await screen.findByRole('link', { name: 'Renovação anual' })).toHaveAttribute('href', '/negociacoes/3')
    expect(screen.getByRole('link', { name: 'Ana Souza' })).toHaveAttribute('href', '/clientes/7')
    expect(await screen.findByText('2 vendas')).toBeInTheDocument()

    await userEvent.type(screen.getByLabelText('Buscar por título'), 'renova')
    await userEvent.selectOptions(screen.getByLabelText('Cliente'), '7')

    // filtrar volta à primeira página
    await vi.waitFor(() =>
      expect(api.chamadas('GET').map(([url]) => url)).toContain(
        '/api/v1/negociacoes?clienteId=7&titulo=renova&pagina=0&tamanho=20',
      ),
    )
  })

  it('oferece limpar os filtros quando nada é encontrado', async () => {
    simularApi({
      'GET /clientes': () => json(pagina([ana])),
      'GET /negociacoes': (busca) => json(pagina(busca.get('clienteId') ? [] : [NEGOCIACAO])),
      'GET /vendas': () => json(pagina([])),
    })
    renderizar(<NegociacoesPage />, '/negociacoes?clienteId=7&titulo=xyz')

    await userEvent.click(await screen.findByRole('button', { name: 'Limpar filtros' }))

    expect(await screen.findByRole('link', { name: 'Renovação anual' })).toBeInTheDocument()
    expect(screen.getByLabelText('Buscar por título')).toHaveValue('')
  })
})

describe('NegociacaoDetalhePage', () => {
  function abrirDetalhe() {
    renderizar(
      <Routes>
        <Route path="/negociacoes/:id" element={<NegociacaoDetalhePage />} />
      </Routes>,
      '/negociacoes/3',
    )
  }

  it('vincula uma venda do cliente e atualiza a lista', async () => {
    let vinculada = false
    const buscas: string[] = []
    const api = simularApi({
      'GET /negociacoes/3': () => json(NEGOCIACAO),
      'GET /negociacoes/3/vendas': () => json(vinculada ? [{ ...VENDA, negociacaoId: 3 }] : []),
      'GET /vendas': (busca) => {
        buscas.push(busca.toString())
        return json(
          pagina([
            { ...VENDA, negociacaoId: 9 },
            { ...VENDA, id: 12, negociacaoId: 3 },
          ]),
        )
      },
      'PUT /negociacoes/3/vendas/11': () => {
        vinculada = true
        return json({ ...VENDA, negociacaoId: 3 })
      },
    })
    abrirDetalhe()

    expect(await screen.findByText('Nenhuma venda vinculada.')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Vincular venda' }))
    const painel = screen.getByRole('dialog')
    const selecao = await within(painel).findByLabelText('Venda')
    expect(buscas[0]).toBe('clienteId=7&status=EM_NEGOCIACAO&pagina=0&tamanho=100')
    // a venda que já está nesta negociação não é oferecida
    expect(within(selecao).queryByRole('option', { name: /#12/ })).not.toBeInTheDocument()

    await userEvent.selectOptions(selecao, '11')
    expect(within(painel).getByText(/está na negociação #9/)).toBeInTheDocument()
    await userEvent.click(within(painel).getByRole('button', { name: 'Vincular venda' }))

    expect(await screen.findByRole('link', { name: /Site institucional/ })).toHaveAttribute('href', '/vendas/11')
    expect(api.chamadas('PUT')).toHaveLength(1)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('mantém o painel aberto e mostra a recusa do backend', async () => {
    simularApi({
      'GET /negociacoes/3': () => json(NEGOCIACAO),
      'GET /negociacoes/3/vendas': () => json([]),
      'GET /vendas': () => json(pagina([VENDA])),
      'PUT /negociacoes/3/vendas/11': () =>
        json({ status: 409, detail: 'Venda 11 em FECHADA', codigo: 'REGRA_NEGOCIO' }, 409),
    })
    abrirDetalhe()

    await userEvent.click(await screen.findByRole('button', { name: 'Vincular venda' }))
    const painel = screen.getByRole('dialog')
    await userEvent.selectOptions(await within(painel).findByLabelText('Venda'), '11')
    await userEvent.click(within(painel).getByRole('button', { name: 'Vincular venda' }))

    expect(await within(painel).findByRole('alert')).toHaveTextContent('Venda 11 em FECHADA')
  })

  it('mostra o erro quando a negociação não existe', async () => {
    simularApi({
      'GET /negociacoes/3': () => json({ status: 404, detail: 'Negociacao 3 nao encontrada' }, 404),
    })
    abrirDetalhe()
    expect(await screen.findByRole('alert')).toHaveTextContent('Negociacao 3 nao encontrada')
  })
})
