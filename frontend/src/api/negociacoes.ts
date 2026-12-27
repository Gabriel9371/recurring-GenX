import { montarQuery, requisitar } from './client'
import type { AtualizarNegociacaoRequest, CriarNegociacaoRequest, Negociacao, Pagina, Venda } from './types'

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

  criar: (dados: CriarNegociacaoRequest) => requisitar<Negociacao>('/negociacoes', { method: 'POST', body: dados }),

  atualizar: (id: number, dados: AtualizarNegociacaoRequest) =>
    requisitar<Negociacao>(`/negociacoes/${id}`, { method: 'PUT', body: dados }),

  /** Todas as vendas vinculadas, por ordem de cadastro (sem paginação). */
  vendas: (id: number, signal?: AbortSignal) => requisitar<Venda[]>(`/negociacoes/${id}/vendas`, { signal }),

  vincularVenda: (id: number, vendaId: number) =>
    requisitar<Venda>(`/negociacoes/${id}/vendas/${vendaId}`, { method: 'PUT' }),
}
