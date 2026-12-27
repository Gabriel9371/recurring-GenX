import type { SituacaoParcela } from '../../api/types'

export interface ProporcoesVisuais {
  /** Fração da célula preenchida pelo valor recebido líquido (0 a 1). */
  liquido: number
  /** Fração da célula marcada como estornada (0 a 1), após o líquido. */
  estornado: number
}

function fracao(parte: number, todo: number): number {
  if (!Number.isFinite(parte) || !Number.isFinite(todo) || todo <= 0 || parte <= 0) return 0
  return Math.min(parte / todo, 1)
}

/**
 * Proporções usadas APENAS para desenhar a célula da régua. Os valores vêm
 * da API (/parcelas-comissao/{id}/situacao); nenhuma regra financeira é
 * aplicada aqui: a situação e os saldos exibidos são sempre os da API.
 */
export function proporcoesVisuais(situacao: SituacaoParcela | undefined): ProporcoesVisuais {
  if (!situacao) return { liquido: 0, estornado: 0 }
  const liquido = fracao(situacao.valorRecebidoLiquido, situacao.valorParcela)
  const estornado = Math.min(fracao(situacao.totalEstornado, situacao.valorParcela), 1 - liquido)
  return { liquido, estornado }
}
