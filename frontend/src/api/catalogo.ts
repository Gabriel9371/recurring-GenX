import { montarQuery, requisitar, requisitarOpcional } from './client'
import type { Categoria, DataISO, Produto, RegraComissao } from './types'

export const catalogoApi = {
  categorias: (signal?: AbortSignal) => requisitar<Categoria[]>('/categorias', { signal }),

  produtos: (signal?: AbortSignal) => requisitar<Produto[]>('/produtos', { signal }),

  produto: (id: number, signal?: AbortSignal) => requisitar<Produto>(`/produtos/${id}`, { signal }),

  /** Regra de comissão vigente do produto na data; null quando não há regra. */
  regraVigente: (produtoId: number, data: DataISO, signal?: AbortSignal) =>
    requisitarOpcional<RegraComissao>(`/produtos/${produtoId}/regra-comissao-vigente${montarQuery({ data })}`, signal),
}
