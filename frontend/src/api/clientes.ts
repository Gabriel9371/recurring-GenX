import { montarQuery, requisitar } from './client'
import type { Cliente, ClienteRequest, Pagina } from './types'

export interface PesquisaClientes {
  nome?: string
  pagina?: number
  tamanho?: number
}

export const clientesApi = {
  pesquisar: ({ nome, pagina = 0, tamanho = 20 }: PesquisaClientes, signal?: AbortSignal) =>
    requisitar<Pagina<Cliente>>(`/clientes${montarQuery({ nome, pagina, tamanho })}`, { signal }),

  buscar: (id: number, signal?: AbortSignal) => requisitar<Cliente>(`/clientes/${id}`, { signal }),

  criar: (dados: ClienteRequest) => requisitar<Cliente>('/clientes', { method: 'POST', body: dados }),

  atualizar: (id: number, dados: ClienteRequest) =>
    requisitar<Cliente>(`/clientes/${id}`, { method: 'PUT', body: dados }),

  inativar: (id: number) => requisitar<Cliente>(`/clientes/${id}/inativar`, { method: 'POST' }),

  ativar: (id: number) => requisitar<Cliente>(`/clientes/${id}/ativar`, { method: 'POST' }),
}
