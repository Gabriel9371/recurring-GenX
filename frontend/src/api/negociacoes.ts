import { montarQuery, requisitar } from './client'
import type { Negociacao, Pagina } from './types'

export interface PesquisaNegociacoes {
  clienteId?: number
  titulo?: string
  pagina?: number
  tamanho?: number
}

export const negociacoesApi = {
  pesquisar: ({ clienteId, titulo, pagina = 0, tamanho = 20 }: PesquisaNegociacoes, signal?: AbortSignal) =>
    requisitar<Pagina<Negociacao>>(`/negociacoes${montarQuery({ clienteId, titulo, pagina, tamanho })}`, { signal }),

  buscar: (id: number, signal?: AbortSignal) => requisitar<Negociacao>(`/negociacoes/${id}`, { signal }),
}
