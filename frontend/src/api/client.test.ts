import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, MENSAGEM_SEM_CONEXAO, montarQuery, requisitar, requisitarOpcional } from './client'

function respostaJson(status: number, corpo: unknown, tipo = 'application/json') {
  return new Response(JSON.stringify(corpo), { status, headers: { 'content-type': tipo } })
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('montarQuery', () => {
  it('ignora valores vazios', () => {
    expect(montarQuery({ nome: 'Ana', pagina: 0, status: undefined, x: '', y: null })).toBe('?nome=Ana&pagina=0')
  })
  it('devolve texto vazio sem parâmetros', () => {
    expect(montarQuery({})).toBe('')
  })
})

describe('requisitar', () => {
  it('envia JSON para /api/v1 e devolve o corpo', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(respostaJson(201, { id: 7 }))
    vi.stubGlobal('fetch', fetchFalso)

    const resultado = await requisitar<{ id: number }>('/clientes', { method: 'POST', body: { nome: 'Ana' } })

    expect(resultado).toEqual({ id: 7 })
    const [url, init] = fetchFalso.mock.calls[0]
    expect(url).toBe('/api/v1/clientes')
    expect(init.method).toBe('POST')
    expect(init.body).toBe('{"nome":"Ana"}')
    expect(init.headers['Content-Type']).toBe('application/json')
  })

  it('converte Problem Details em ApiError com código e erros de campo', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        respostaJson(
          400,
          {
            title: 'Requisicao invalida',
            status: 400,
            detail: 'Um ou mais campos sao invalidos',
            codigo: 'DADOS_INVALIDOS',
            erros: [{ campo: 'nome', mensagem: 'nao deve estar em branco' }],
          },
          'application/problem+json',
        ),
      ),
    )

    const erro = await requisitar('/clientes').catch((e: unknown) => e)

    expect(erro).toBeInstanceOf(ApiError)
    const apiErro = erro as ApiError
    expect(apiErro.status).toBe(400)
    expect(apiErro.codigo).toBe('DADOS_INVALIDOS')
    expect(apiErro.message).toBe('Um ou mais campos sao invalidos')
    expect(apiErro.erros).toEqual([{ campo: 'nome', mensagem: 'nao deve estar em branco' }])
  })

  it('informa falta de conexão quando o fetch falha', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    const erro = (await requisitar('/clientes').catch((e: unknown) => e)) as ApiError
    expect(erro.status).toBe(0)
    expect(erro.message).toBe(MENSAGEM_SEM_CONEXAO)
  })

  it('trata 5xx sem corpo (proxy sem backend) como falta de conexão', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 502 })))
    const erro = (await requisitar('/clientes').catch((e: unknown) => e)) as ApiError
    expect(erro.codigo).toBe('SEM_CONEXAO')
  })
})

describe('requisitarOpcional', () => {
  it('devolve null em 404', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(respostaJson(404, { detail: 'Comissao da venda 3 nao encontrada', codigo: 'RECURSO_NAO_ENCONTRADO' })),
    )
    await expect(requisitarOpcional('/vendas/3/comissao')).resolves.toBeNull()
  })

  it('repassa outros erros', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respostaJson(409, { detail: 'Conflito', codigo: 'REGRA_NEGOCIO' })))
    await expect(requisitarOpcional('/vendas/3/comissao')).rejects.toBeInstanceOf(ApiError)
  })
})
