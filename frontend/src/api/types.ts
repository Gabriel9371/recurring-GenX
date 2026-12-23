/*
 * Tipos da API REST (/api/v1), espelhando os DTOs do backend
 * (interfaces/rest/dto). Datas LocalDate chegam como "AAAA-MM-DD";
 * OffsetDateTime como ISO 8601; BigDecimal como número.
 */

export type DataISO = string
export type DataHoraISO = string

export interface Pagina<T> {
  conteudo: T[]
  pagina: number
  tamanho: number
  totalElementos: number
  totalPaginas: number
}

// ------------------------------------------------------------------ enums

export type TipoPessoa = 'FISICA' | 'JURIDICA'
export type StatusVenda = 'EM_NEGOCIACAO' | 'FECHADA' | 'CANCELADA' | 'PERDIDA'
export type StatusComissao = 'ATIVA' | 'CANCELADA'
export type StatusContrato = 'PENDENTE' | 'ATIVO' | 'SUSPENSO' | 'CANCELADO'
export type ModeloCobranca = 'UNICA' | 'RECORRENTE' | 'INICIAL_RECORRENTE'
export type BaseCalculoComissao = 'VALOR_UNICO' | 'ADESAO' | 'MENSALIDADE'
export type TipoCalculoComissao = 'VALOR_INTEGRAL' | 'PERCENTUAL' | 'VALOR_FIXO'
export type SituacaoRecebimentoParcela = 'EM_ABERTO' | 'PARCIALMENTE_RECEBIDA' | 'QUITADA'

// --------------------------------------------------------------- clientes

export interface Cliente {
  id: number
  tipoPessoa: TipoPessoa
  nome: string
  documento: string | null
  email: string | null
  telefone: string | null
  observacao: string | null
  ativo: boolean
  inativadoEm: DataHoraISO | null
  criadoEm: DataHoraISO
  atualizadoEm: DataHoraISO
}

export interface ClienteRequest {
  tipoPessoa: TipoPessoa
  nome: string
  documento?: string | null
  email?: string | null
  telefone?: string | null
  observacao?: string | null
}

// --------------------------------------------------------------- catálogo

export interface Categoria {
  id: number
  nome: string
  descricao: string | null
  ativo: boolean
}

export interface Produto {
  id: number
  categoriaId: number
  categoriaNome: string
  produtoPaiId: number | null
  produtoPaiNome: string | null
  nome: string
  descricao: string | null
  modeloCobranca: ModeloCobranca
  precoPadraoUnico: number | null
  precoPadraoAdesao: number | null
  precoPadraoMensalidade: number | null
  ativo: boolean
}

export interface RegraComissao {
  id: number
  produtoId: number
  nome: string
  descricao: string | null
  baseCalculo: BaseCalculoComissao
  tipoCalculo: TipoCalculoComissao
  percentual: number | null
  valorFixo: number | null
  quantidadeParcelas: number
  vigenciaInicio: DataISO
  vigenciaFim: DataISO | null
  ativo: boolean
}

// ------------------------------------------------------------ negociações

export interface Negociacao {
  id: number
  clienteId: number
  clienteNome: string
  titulo: string
  descricao: string | null
  dataInicio: DataISO
  criadoEm: DataHoraISO
  atualizadoEm: DataHoraISO
}

/** O cliente é definido na criação e não muda depois. */
export interface AtualizarNegociacaoRequest {
  titulo: string
  descricao?: string | null
  dataInicio: DataISO
}

export interface CriarNegociacaoRequest extends AtualizarNegociacaoRequest {
  clienteId: number
}

// ----------------------------------------------------------------- vendas

export interface Venda {
  id: number
  clienteId: number
  clienteNome: string
  produtoId: number
  produtoNome: string
  negociacaoId: number | null
  status: StatusVenda
  valorUnico: number | null
  valorAdesao: number | null
  valorMensalidade: number | null
  dataVenda: DataISO | null
  dataFechamento: DataISO | null
  dataCancelamento: DataISO | null
  motivoCancelamento: string | null
  observacao: string | null
  criadoEm: DataHoraISO
  atualizadoEm: DataHoraISO
}

export interface VendaRequest {
  clienteId: number
  produtoId: number
  negociacaoId?: number | null
  valorUnico?: number | null
  valorAdesao?: number | null
  valorMensalidade?: number | null
  observacao?: string | null
}

export interface VendaFiltro {
  clienteId?: number
  produtoId?: number
  negociacaoId?: number
  status?: StatusVenda
  dataVendaDe?: DataISO
  dataVendaAte?: DataISO
}

export interface FecharVendaRequest {
  dataVenda: DataISO
  dataFechamento: DataISO
}

export interface CancelamentoRequest {
  dataCancelamento: DataISO
  motivo: string
}

export interface VendaFechada {
  venda: Venda
  comissao: Comissao
}

// --------------------------------------------------------------- comissão

export interface RegraAplicada {
  regraComissaoId: number
  nome: string
  baseCalculo: BaseCalculoComissao
  tipoCalculo: TipoCalculoComissao
  percentual: number | null
  valorFixo: number | null
  quantidadeParcelas: number
}

export interface ParcelaComissao {
  id: number
  numero: number
  valor: number
  /** Pode vir nula: a regra não define data prevista para cada parcela. */
  dataPrevistaPagamento: DataISO | null
}

export interface Comissao {
  id: number
  vendaId: number
  regraAplicada: RegraAplicada
  valorBase: number
  valorTotal: number
  status: StatusComissao
  dataCancelamento: DataISO | null
  motivoCancelamento: string | null
  parcelas: ParcelaComissao[]
  criadoEm: DataHoraISO
  atualizadoEm: DataHoraISO
}

export interface SituacaoParcela {
  parcelaComissaoId: number
  comissaoId: number
  numero: number
  valorParcela: number
  totalRecebido: number
  totalEstornado: number
  valorRecebidoLiquido: number
  saldoRestante: number
  situacao: SituacaoRecebimentoParcela
}

// ------------------------------------------------- recebimentos e estornos

export interface Recebimento {
  id: number
  parcelaComissaoId: number
  parcelaNumero: number
  comissaoId: number
  valor: number
  dataRecebimento: DataISO
  observacao: string | null
  totalEstornado: number
  valorLiquido: number
  criadoEm: DataHoraISO
}

export interface RegistrarRecebimentoRequest {
  parcelaComissaoId: number
  valor: number
  dataRecebimento: DataISO
  observacao?: string | null
}

export interface Estorno {
  id: number
  recebimentoId: number
  valor: number
  dataEstorno: DataISO
  motivo: string
  criadoEm: DataHoraISO
}

export interface RegistrarEstornoRequest {
  recebimentoId: number
  valor: number
  dataEstorno: DataISO
  motivo: string
}

// -------------------------------------------------------------- contratos

export interface Contrato {
  id: number
  vendaId: number
  clienteId: number
  clienteNome: string
  produtoId: number
  produtoNome: string
  status: StatusContrato
  dataInicio: DataISO | null
  dataFim: DataISO | null
  valorMensalidade: number | null
  diaVencimento: number | null
  observacao: string | null
  criadoEm: DataHoraISO
  atualizadoEm: DataHoraISO
}

// ------------------------------------------------------------------ erros

export interface ErroCampo {
  campo: string
  mensagem: string
}

/** Corpo application/problem+json devolvido pelo ApiExceptionHandler. */
export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  codigo?: string
  erros?: ErroCampo[]
}
