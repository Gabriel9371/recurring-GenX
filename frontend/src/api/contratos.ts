import { montarQuery, requisitar } from './client'
import type {
  AlterarStatusContratoRequest,
  AtualizarContratoRequest,
  Contrato,
  CriarContratoRequest,
  HistoricoContrato,
  Pagina,
  RegistrarRenovacaoRequest,
  Renovacao,
  StatusContrato,
} from './types'

export interface PesquisaContratos {
  clienteId?: number
  status?: StatusContrato
  pagina?: number
  tamanho?: number
}

export interface PesquisaHistorico {
  pagina?: number
  tamanho?: number
}

export const contratosApi = {
  pesquisar: ({ clienteId, status, pagina = 0, tamanho = 20 }: PesquisaContratos, signal?: AbortSignal) =>
    requisitar<Pagina<Contrato>>(`/contratos${montarQuery({ clienteId, status, pagina, tamanho })}`, { signal }),

  buscar: (id: number, signal?: AbortSignal) => requisitar<Contrato>(`/contratos/${id}`, { signal }),

  criar: (dados: CriarContratoRequest) => requisitar<Contrato>('/contratos', { method: 'POST', body: dados }),

  /** Substitui todos os campos editáveis: o que não for enviado é apagado. */
  atualizar: (id: number, dados: AtualizarContratoRequest) =>
    requisitar<Contrato>(`/contratos/${id}`, { method: 'PUT', body: dados }),

  alterarStatus: (id: number, dados: AlterarStatusContratoRequest) =>
    requisitar<Contrato>(`/contratos/${id}/status`, { method: 'PUT', body: dados }),

  /** Do registro mais antigo para o mais recente. */
  historico: (id: number, { pagina = 0, tamanho = 20 }: PesquisaHistorico, signal?: AbortSignal) =>
    requisitar<Pagina<HistoricoContrato>>(`/contratos/${id}/historico${montarQuery({ pagina, tamanho })}`, { signal }),

  /** Todas as renovações, por número (sem paginação). */
  renovacoes: (id: number, signal?: AbortSignal) => requisitar<Renovacao[]>(`/contratos/${id}/renovacoes`, { signal }),

  renovar: (dados: RegistrarRenovacaoRequest) =>
    requisitar<Renovacao>('/renovacoes', { method: 'POST', body: dados }),
}
