import { QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import type { Cliente } from '../../api/types'
import { criarQueryClient } from '../../app/queryClient'
import { AvisosProvider } from '../../components/Avisos'
import { PainelCliente } from './PainelCliente'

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

function renderizar(props: Partial<Parameters<typeof PainelCliente>[0]> = {}) {
  const aoFechar = vi.fn()
  const aoSalvar = vi.fn()
  render(
    <QueryClientProvider client={criarQueryClient()}>
      <AvisosProvider>
        <PainelCliente aoFechar={aoFechar} aoSalvar={aoSalvar} {...props} />
      </AvisosProvider>
    </QueryClientProvider>,
  )
  return { aoFechar, aoSalvar }
}

describe('PainelCliente', () => {
  it('valida o nome antes de chamar a API', async () => {
    const fetchFalso = vi.fn()
    vi.stubGlobal('fetch', fetchFalso)
    renderizar()

    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar cliente' }))

    expect(await screen.findByText('Informe o nome.')).toBeInTheDocument()
    expect(fetchFalso).not.toHaveBeenCalled()
  })

  it('pontua o CPF ao sair do campo e recusa número inválido', async () => {
    const fetchFalso = vi.fn()
    vi.stubGlobal('fetch', fetchFalso)
    renderizar()

    await userEvent.type(screen.getByLabelText('Nome'), 'Ana')
    await userEvent.type(screen.getByLabelText(/^CPF/), '52998224726')
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar cliente' }))

    expect(await screen.findByText('CPF inválido. Confira os números.')).toBeInTheDocument()
    expect(screen.getByLabelText(/^CPF/)).toHaveValue('529.982.247-26')
    expect(fetchFalso).not.toHaveBeenCalled()
  })

  it('aceita manter um número inválido já salvo ao editar o resto', async () => {
    const cliente = { id: 5, tipoPessoa: 'FISICA', nome: 'Ana', documento: '12345678901', ativo: true } as Cliente
    const fetchFalso = vi.fn().mockResolvedValue(
      new Response(JSON.stringify(cliente), { status: 200, headers: { 'content-type': 'application/json' } }),
    )
    vi.stubGlobal('fetch', fetchFalso)
    const { aoSalvar } = renderizar({ cliente })

    await userEvent.type(screen.getByLabelText('Nome'), ' Souza')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))
    await vi.waitFor(() => expect(aoSalvar).toHaveBeenCalled())
  })

  it('envia o cadastro e normaliza campos opcionais vazios', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ id: 5, nome: 'Ana Souza', ativo: true }), {
        status: 201,
        headers: { 'content-type': 'application/json' },
      }),
    )
    vi.stubGlobal('fetch', fetchFalso)
    const { aoFechar, aoSalvar } = renderizar()

    await userEvent.type(screen.getByLabelText('Nome'), '  Ana Souza ')
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar cliente' }))

    await vi.waitFor(() => expect(aoSalvar).toHaveBeenCalled())
    const [url, init] = fetchFalso.mock.calls[0]
    expect(url).toBe('/api/v1/clientes')
    expect(JSON.parse(init.body)).toEqual({
      tipoPessoa: 'FISICA',
      nome: 'Ana Souza',
      documento: null,
      email: null,
      telefone: null,
      observacao: null,
    })
    expect(aoFechar).toHaveBeenCalled()
  })

  // mesmo formato das respostas do backend (Problem Details com codigo e erros)
  it('mostra no campo o erro de validação (400) devolvido pela API', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            status: 400,
            title: 'Requisicao invalida',
            detail: 'Um ou mais campos sao invalidos',
            codigo: 'DADOS_INVALIDOS',
            erros: [{ campo: 'email', mensagem: 'deve ser um endereço de e-mail bem formado' }],
          }),
          { status: 400, headers: { 'content-type': 'application/problem+json' } },
        ),
      ),
    )
    renderizar()

    await userEvent.type(screen.getByLabelText('Nome'), 'Ana')
    await userEvent.type(screen.getByLabelText(/E-mail/), 'ana@exemplo.com')
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar cliente' }))

    expect(await screen.findByText('deve ser um endereço de e-mail bem formado')).toBeInTheDocument()
    expect(screen.getByLabelText(/E-mail/)).toHaveAttribute('aria-invalid', 'true')
    // o erro já exibido no campo não se repete no alerta
    expect(screen.getByRole('alert')).not.toHaveTextContent('bem formado')
  })

  it('mostra o conflito de documento duplicado (409) no alerta', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            status: 409,
            title: 'Conflito',
            detail: 'Já existe um cliente com este documento.',
            codigo: 'UNICIDADE',
          }),
          { status: 409, headers: { 'content-type': 'application/problem+json' } },
        ),
      ),
    )
    const { aoFechar } = renderizar()

    await userEvent.type(screen.getByLabelText('Nome'), 'Ana')
    await userEvent.type(screen.getByLabelText(/CPF/), '52998224725')
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar cliente' }))

    const alerta = await screen.findByRole('alert')
    expect(alerta).toHaveTextContent('Não foi possível concluir')
    expect(alerta).toHaveTextContent('Já existe um cliente com este documento.')
    expect(aoFechar).not.toHaveBeenCalled()
  })
})
