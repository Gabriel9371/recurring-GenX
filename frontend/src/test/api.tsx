import { QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import type { ReactNode } from 'react'
import { MemoryRouter } from 'react-router'
import { vi } from 'vitest'
import { criarQueryClient } from '../app/queryClient'
import { AvisosProvider } from '../components/Avisos'

/** jsdom não implementa <dialog>.showModal nem scrollIntoView. */
export function simularDialogo() {
  Element.prototype.scrollIntoView ??= () => {}
  HTMLDialogElement.prototype.showModal ??= function (this: HTMLDialogElement) {
    this.setAttribute('open', '')
  }
  HTMLDialogElement.prototype.close ??= function (this: HTMLDialogElement) {
    this.removeAttribute('open')
  }
}

export function pagina<T>(conteudo: T[], totalElementos = conteudo.length) {
  return { conteudo, pagina: 0, tamanho: 20, totalElementos, totalPaginas: Math.ceil(totalElementos / 20) }
}

export function json(corpo: unknown, status = 200) {
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { 'content-type': status >= 400 ? 'application/problem+json' : 'application/json' },
  })
}

/** Rotas por "MÉTODO /caminho" (sem query). Uma chamada fora da lista falha o teste. */
export function simularApi(rotas: Record<string, (busca: URLSearchParams) => Response>) {
  const fetchFalso = vi.fn(async (url: string, init?: RequestInit) => {
    const { pathname, searchParams } = new URL(url, 'http://local')
    const chave = `${init?.method ?? 'GET'} ${pathname.replace('/api/v1', '')}`
    const rota = rotas[chave]
    if (!rota) throw new Error(`Chamada não prevista: ${chave}`)
    return rota(searchParams)
  })
  vi.stubGlobal('fetch', fetchFalso)
  const doMetodo = (metodo: string) => fetchFalso.mock.calls.filter(([, init]) => (init?.method ?? 'GET') === metodo)
  return {
    urls: () => doMetodo('GET').map(([url]) => url),
    enviados: (metodo: 'POST' | 'PUT') =>
      doMetodo(metodo).map(([url, init]) => ({
        url: url.replace('/api/v1', ''),
        corpo: init?.body ? JSON.parse(init.body as string) : undefined,
      })),
  }
}

export function renderizar(conteudo: ReactNode, rota = '/') {
  render(
    <QueryClientProvider client={criarQueryClient()}>
      <AvisosProvider>
        <MemoryRouter initialEntries={[rota]}>{conteudo}</MemoryRouter>
      </AvisosProvider>
    </QueryClientProvider>,
  )
}
