import type { ErroCampo, ProblemDetail } from './types'

/** Prefixo da API. Em desenvolvimento, o Vite repassa /api para o backend. */
export const API_BASE = '/api/v1'

/**
 * Falha de uma chamada à API. Para respostas Problem Details, carrega o
 * status HTTP, o `codigo` do backend e os erros por campo (validação).
 * Status 0 indica que o backend não respondeu.
 */
export class ApiError extends Error {
  readonly status: number
  readonly codigo: string | null
  readonly erros: ErroCampo[]

  constructor(status: number, mensagem: string, codigo: string | null = null, erros: ErroCampo[] = []) {
    super(mensagem)
    this.name = 'ApiError'
    this.status = status
    this.codigo = codigo
    this.erros = erros
  }

  get naoEncontrado(): boolean {
    return this.status === 404
  }
}

export const MENSAGEM_SEM_CONEXAO =
  'Não foi possível conectar à API. Verifique se o backend está rodando em http://localhost:8080.'

type Parametro = string | number | boolean | null | undefined

/** Monta a query string ignorando valores vazios. */
export function montarQuery(parametros: Record<string, Parametro>): string {
  const busca = new URLSearchParams()
  for (const [chave, valor] of Object.entries(parametros)) {
    if (valor === undefined || valor === null || valor === '') continue
    busca.set(chave, String(valor))
  }
  const texto = busca.toString()
  return texto ? `?${texto}` : ''
}

async function lerProblema(resposta: Response): Promise<ApiError> {
  let corpo: ProblemDetail | null = null
  const tipo = resposta.headers.get('content-type') ?? ''
  if (tipo.includes('json')) {
    try {
      corpo = (await resposta.json()) as ProblemDetail
    } catch {
      corpo = null
    }
  }
  if (!corpo && resposta.status >= 500) {
    // O proxy do Vite responde 500/502/504 sem corpo quando o backend está fora do ar.
    return new ApiError(resposta.status, MENSAGEM_SEM_CONEXAO, 'SEM_CONEXAO')
  }
  const mensagem = corpo?.detail ?? corpo?.title ?? `Falha na requisição (HTTP ${resposta.status})`
  return new ApiError(resposta.status, mensagem, corpo?.codigo ?? null, corpo?.erros ?? [])
}

interface Opcoes {
  method?: 'GET' | 'POST' | 'PUT'
  body?: unknown
  signal?: AbortSignal
}

/** Chamada JSON à API. Lança ApiError em qualquer resposta não 2xx. */
export async function requisitar<T>(caminho: string, opcoes: Opcoes = {}): Promise<T> {
  const { method = 'GET', body, signal } = opcoes
  let resposta: Response
  try {
    resposta = await fetch(`${API_BASE}${caminho}`, {
      method,
      signal,
      headers: {
        Accept: 'application/json, application/problem+json',
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch (erro) {
    if (erro instanceof DOMException && erro.name === 'AbortError') throw erro
    throw new ApiError(0, MENSAGEM_SEM_CONEXAO, 'SEM_CONEXAO')
  }

  if (!resposta.ok) {
    throw await lerProblema(resposta)
  }
  if (resposta.status === 204) {
    return undefined as T
  }
  return (await resposta.json()) as T
}

/** Como `requisitar`, mas devolve null quando o recurso não existe (404). */
export async function requisitarOpcional<T>(caminho: string, signal?: AbortSignal): Promise<T | null> {
  try {
    return await requisitar<T>(caminho, { signal })
  } catch (erro) {
    if (erro instanceof ApiError && erro.naoEncontrado) return null
    throw erro
  }
}

/** Mensagem legível para qualquer erro capturado. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof ApiError) return erro.message
  if (erro instanceof Error) return erro.message
  return 'Erro inesperado.'
}
