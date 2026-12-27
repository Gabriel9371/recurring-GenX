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
  /** Mensal: rende uma comissão por mês enquanto o contrato estiver ativo. */
  recorrente: boolean
  ativo: boolean
  /** Já gerou comissão: só nome, descrição e fim da vigência podem mudar. */
  usada: boolean
}

export interface CategoriaRequest {
  nome: string
  descricao: string | null
}

export type ProdutoRequest = Omit<Produto, 'id' | 'categoriaNome' | 'produtoPaiNome' | 'ativo'>

export type RegraComissaoRequest = Omit<RegraComissao, 'id' | 'produtoId' | 'ativo' | 'usada'>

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
  /** Nula quando o produto só tem comissão mensal. */
  comissao: Comissao | null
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
  /** Nula só em comissões canceladas antes de existir a previsão. */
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

/** Comissão de um mês de contrato, sempre com uma parcela. */
export interface ComissaoMensal {
  comissaoId: number
  parcelaId: number
  dataPrevista: DataISO
  valorBase: number
  valor: number
  /** Já desconta os estornos. */
  valorRecebido: number
  status: StatusComissao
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

/** Parcela de comissão ativa, de qualquer venda. */
export interface ParcelaCarteira {
  parcelaId: number
  comissaoId: number
  vendaId: number
  clienteId: number
  clienteNome: string
  produtoNome: string
  numero: number
  totalParcelas: number
  /** Comissão de um mês de contrato. */
  mensal: boolean
  dataPrevista: DataISO | null
  valor: number
  /** Já desconta os estornos. */
  valorRecebido: number
  saldo: number
  situacao: SituacaoRecebimentoParcela
  /** Tem saldo e a data prevista já passou. */
  atrasada: boolean
}

/** A_RECEBER inclui as atrasadas. */
export type FiltroSituacaoParcela = 'A_RECEBER' | 'ATRASADA' | 'RECEBIDA'

export interface ParcelaFiltro {
  clienteId?: number
  situacao?: FiltroSituacaoParcela
  dataPrevistaDe?: DataISO
  dataPrevistaAte?: DataISO
}

/** Soma de todas as páginas de uma pesquisa de parcelas. */
export interface TotaisCarteira {
  valor: number
  valorRecebido: number
  saldo: number
}

export interface ResumoFinanceiro {
  totalAReceber: number
  valorAtrasado: number
  parcelasAtrasadas: number
  /** Nula se nada está previsto de hoje em diante. */
  proximaData: DataISO | null
  valorProximaData: number
  recebidoNoMes: number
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

/** Contratos ativos e o que eles rendem por mês. */
export interface Recorrencia {
  contratosAtivos: number
  mensalidades: number
  /** Pelas regras mensais atuais de cada produto. */
  comissaoMensal: number
}

/** Campos editáveis do contrato. Na alteração, campo ausente ou nulo é apagado. */
export interface AtualizarContratoRequest {
  dataInicio?: DataISO | null
  dataFim?: DataISO | null
  valorMensalidade?: number | null
  diaVencimento?: number | null
  observacao?: string | null
  /** Vai para o histórico, não para o contrato. */
  motivo?: string | null
}

export interface CriarContratoRequest extends AtualizarContratoRequest {
  vendaId: number
}

export interface AlterarStatusContratoRequest {
  status: StatusContrato
  motivo?: string | null
}

export interface Renovacao {
  id: number
  contratoId: number
  numero: number
  dataRenovacao: DataISO
  periodoInicio: DataISO
  periodoFim: DataISO | null
  valorMensalidadeAnterior: number | null
  /** Nulo: a renovação manteve a mensalidade. */
  valorMensalidadeNovo: number | null
  observacao: string | null
  criadoEm: DataHoraISO
}

export interface RegistrarRenovacaoRequest {
  contratoId: number
  dataRenovacao: DataISO
  periodoInicio: DataISO
  /** Passa a ser o fim do contrato; nulo remove o fim atual. */
  periodoFim: DataISO | null
  /** Nulo mantém a mensalidade atual. */
  valorMensalidadeNovo: number | null
  observacao?: string | null
  motivo?: string | null
}

/** Registro do histórico: estado completo antes e depois de cada mudança. */
export interface HistoricoContrato {
  id: number
  contratoId: number
  renovacaoId: number | null
  descricao: string
  motivo: string | null
  ocorridoEm: DataHoraISO
  statusAnterior: StatusContrato | null
  statusNovo: StatusContrato | null
  valorMensalidadeAnterior: number | null
  valorMensalidadeNovo: number | null
  diaVencimentoAnterior: number | null
  diaVencimentoNovo: number | null
  dataInicioAnterior: DataISO | null
  dataInicioNovo: DataISO | null
  dataFimAnterior: DataISO | null
  dataFimNovo: DataISO | null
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
