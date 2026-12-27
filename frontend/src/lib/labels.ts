import type {
  BaseCalculoComissao,
  FiltroSituacaoParcela,
  ModeloCobranca,
  SituacaoRecebimentoParcela,
  StatusComissao,
  StatusContrato,
  StatusVenda,
  TipoCalculoComissao,
  TipoPessoa,
} from '../api/types'

/** Tom visual de um status: cada um mapeia para uma cor semântica. */
export type Tom = 'ceu' | 'menta' | 'pessego' | 'rosa' | 'neutro'

export interface Rotulo {
  texto: string
  tom: Tom
}

export const STATUS_VENDA: Record<StatusVenda, Rotulo> = {
  EM_NEGOCIACAO: { texto: 'Em negociação', tom: 'ceu' },
  FECHADA: { texto: 'Fechada', tom: 'menta' },
  PERDIDA: { texto: 'Perdida', tom: 'rosa' },
  CANCELADA: { texto: 'Cancelada', tom: 'rosa' },
}

export const STATUS_COMISSAO: Record<StatusComissao, Rotulo> = {
  ATIVA: { texto: 'Ativa', tom: 'menta' },
  CANCELADA: { texto: 'Cancelada', tom: 'rosa' },
}

export const STATUS_CONTRATO: Record<StatusContrato, Rotulo> = {
  PENDENTE: { texto: 'Falta ativar', tom: 'pessego' },
  ATIVO: { texto: 'Ativo', tom: 'menta' },
  SUSPENSO: { texto: 'Suspenso', tom: 'pessego' },
  CANCELADO: { texto: 'Cancelado', tom: 'rosa' },
}

export const SITUACAO_PARCELA: Record<SituacaoRecebimentoParcela, Rotulo> = {
  EM_ABERTO: { texto: 'A receber', tom: 'neutro' },
  PARCIALMENTE_RECEBIDA: { texto: 'Recebida em parte', tom: 'pessego' },
  QUITADA: { texto: 'Recebida', tom: 'menta' },
}

export const FILTRO_SITUACAO: Record<FiltroSituacaoParcela, string> = {
  A_RECEBER: 'A receber',
  ATRASADA: 'Atrasadas',
  RECEBIDA: 'Recebidas',
}

export const PARCELA_ATRASADA: Rotulo = { texto: 'Atrasada', tom: 'rosa' }

export const STATUS_CLIENTE = {
  ativo: { texto: 'Ativo', tom: 'menta' },
  inativo: { texto: 'Inativo', tom: 'neutro' },
} satisfies Record<string, Rotulo>

export const TIPO_PESSOA: Record<TipoPessoa, string> = {
  FISICA: 'Pessoa física',
  JURIDICA: 'Pessoa jurídica',
}

export const MODELO_COBRANCA: Record<ModeloCobranca, string> = {
  UNICA: 'Pagamento único',
  RECORRENTE: 'Mensalidade',
  INICIAL_RECORRENTE: 'Adesão + mensalidade',
}

export const BASE_CALCULO: Record<BaseCalculoComissao, string> = {
  VALOR_UNICO: 'Valor da venda',
  ADESAO: 'Adesão',
  MENSALIDADE: 'Mensalidade',
}

export const TIPO_CALCULO: Record<TipoCalculoComissao, string> = {
  VALOR_INTEGRAL: 'O valor todo',
  PERCENTUAL: 'Uma porcentagem',
  VALOR_FIXO: 'Um valor fixo',
}

export const LISTA_STATUS_VENDA = Object.keys(STATUS_VENDA) as StatusVenda[]

export const LISTA_STATUS_CONTRATO = Object.keys(STATUS_CONTRATO) as StatusContrato[]
