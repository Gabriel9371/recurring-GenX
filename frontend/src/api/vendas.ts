import { montarQuery, requisitar, requisitarOpcional } from './client'
import type {
  CancelamentoRequest,
  Comissao,
  Contrato,
  FecharVendaRequest,
  Pagina,
  Venda,
  VendaFechada,
  VendaFiltro,
  VendaRequest,
} from './types'

export interface PesquisaVendas extends VendaFiltro {
  pagina?: number
  tamanho?: number
}

export const vendasApi = {
  pesquisar: ({ pagina = 0, tamanho = 20, ...filtro }: PesquisaVendas, signal?: AbortSignal) =>
    requisitar<Pagina<Venda>>(`/vendas${montarQuery({ ...filtro, pagina, tamanho })}`, { signal }),

  buscar: (id: number, signal?: AbortSignal) => requisitar<Venda>(`/vendas/${id}`, { signal }),

  criar: (dados: VendaRequest) => requisitar<Venda>('/vendas', { method: 'POST', body: dados }),

  atualizar: (id: number, dados: VendaRequest) => requisitar<Venda>(`/vendas/${id}`, { method: 'PUT', body: dados }),

  atualizarObservacao: (id: number, observacao: string | null) =>
    requisitar<Venda>(`/vendas/${id}/observacao`, { method: 'PUT', body: { observacao } }),

  fechar: (id: number, dados: FecharVendaRequest) =>
    requisitar<VendaFechada>(`/vendas/${id}/fechar`, { method: 'POST', body: dados }),

  perder: (id: number) => requisitar<Venda>(`/vendas/${id}/perder`, { method: 'POST' }),

  cancelar: (id: number, dados: CancelamentoRequest) =>
    requisitar<Venda>(`/vendas/${id}/cancelar`, { method: 'POST', body: dados }),

  /** Comissão da venda; null quando a venda não tem comissão. */
  comissao: (id: number, signal?: AbortSignal) => requisitarOpcional<Comissao>(`/vendas/${id}/comissao`, signal),

  /** Contrato vinculado à venda; null quando não existe. */
  contrato: (id: number, signal?: AbortSignal) => requisitarOpcional<Contrato>(`/vendas/${id}/contrato`, signal),
}
