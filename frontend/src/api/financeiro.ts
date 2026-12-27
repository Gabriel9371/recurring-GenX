import { montarQuery, requisitar } from './client'
import type {
  CancelamentoRequest,
  Comissao,
  Estorno,
  Pagina,
  ParcelaCarteira,
  ParcelaFiltro,
  Recebimento,
  RegistrarEstornoRequest,
  RegistrarRecebimentoRequest,
  ResumoFinanceiro,
  SituacaoParcela,
  TotaisCarteira,
} from './types'

export interface PesquisaParcelas extends ParcelaFiltro {
  pagina?: number
  tamanho?: number
}

/** Comissões, parcelas, recebimentos e estornos. */
export const financeiroApi = {
  comissao: (id: number, signal?: AbortSignal) => requisitar<Comissao>(`/comissoes/${id}`, { signal }),

  cancelarComissao: (id: number, dados: CancelamentoRequest) =>
    requisitar<Comissao>(`/comissoes/${id}/cancelar`, { method: 'POST', body: dados }),

  recebimentosDaComissao: (comissaoId: number, signal?: AbortSignal) =>
    requisitar<Recebimento[]>(`/comissoes/${comissaoId}/recebimentos`, { signal }),

  situacaoParcela: (parcelaId: number, signal?: AbortSignal) =>
    requisitar<SituacaoParcela>(`/parcelas-comissao/${parcelaId}/situacao`, { signal }),

  pesquisarParcelas: ({ pagina = 0, tamanho = 20, ...filtro }: PesquisaParcelas, signal?: AbortSignal) =>
    requisitar<Pagina<ParcelaCarteira>>(`/parcelas-comissao${montarQuery({ ...filtro, pagina, tamanho })}`, { signal }),

  totaisParcelas: (filtro: ParcelaFiltro, signal?: AbortSignal) =>
    requisitar<TotaisCarteira>(`/parcelas-comissao/totais${montarQuery({ ...filtro })}`, { signal }),

  resumo: (signal?: AbortSignal) => requisitar<ResumoFinanceiro>('/parcelas-comissao/resumo', { signal }),

  registrarRecebimento: (dados: RegistrarRecebimentoRequest) =>
    requisitar<Recebimento>('/recebimentos', { method: 'POST', body: dados }),

  estornosDoRecebimento: (recebimentoId: number, signal?: AbortSignal) =>
    requisitar<Estorno[]>(`/recebimentos/${recebimentoId}/estornos`, { signal }),

  registrarEstorno: (dados: RegistrarEstornoRequest) =>
    requisitar<Estorno>('/estornos', { method: 'POST', body: dados }),
}
