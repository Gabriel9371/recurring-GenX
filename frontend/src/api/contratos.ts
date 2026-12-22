import { montarQuery, requisitar } from './client'
import type { Contrato, Pagina, StatusContrato } from './types'

export interface PesquisaContratos {
  clienteId?: number
  status?: StatusContrato
  pagina?: number
  tamanho?: number
}

export const contratosApi = {
  pesquisar: ({ clienteId, status, pagina = 0, tamanho = 20 }: PesquisaContratos, signal?: AbortSignal) =>
    requisitar<Pagina<Contrato>>(`/contratos${montarQuery({ clienteId, status, pagina, tamanho })}`, { signal }),
}
