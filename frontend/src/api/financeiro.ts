import { requisitar } from './client'
import type {
  CancelamentoRequest,
  Comissao,
  Estorno,
  Recebimento,
  RegistrarEstornoRequest,
  RegistrarRecebimentoRequest,
  SituacaoParcela,
} from './types'

/** Comissões, parcelas, recebimentos e estornos. */
export const financeiroApi = {
  comissao: (id: number, signal?: AbortSignal) => requisitar<Comissao>(`/comissoes/${id}`, { signal }),

  cancelarComissao: (id: number, dados: CancelamentoRequest) =>
    requisitar<Comissao>(`/comissoes/${id}/cancelar`, { method: 'POST', body: dados }),

  recebimentosDaComissao: (comissaoId: number, signal?: AbortSignal) =>
    requisitar<Recebimento[]>(`/comissoes/${comissaoId}/recebimentos`, { signal }),

  situacaoParcela: (parcelaId: number, signal?: AbortSignal) =>
    requisitar<SituacaoParcela>(`/parcelas-comissao/${parcelaId}/situacao`, { signal }),

  registrarRecebimento: (dados: RegistrarRecebimentoRequest) =>
    requisitar<Recebimento>('/recebimentos', { method: 'POST', body: dados }),

  estornosDoRecebimento: (recebimentoId: number, signal?: AbortSignal) =>
    requisitar<Estorno[]>(`/recebimentos/${recebimentoId}/estornos`, { signal }),

  registrarEstorno: (dados: RegistrarEstornoRequest) =>
    requisitar<Estorno>('/estornos', { method: 'POST', body: dados }),
}
