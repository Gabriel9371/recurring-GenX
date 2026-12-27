import { montarQuery, requisitar, requisitarOpcional } from './client'
import type {
  Categoria,
  CategoriaRequest,
  DataISO,
  Produto,
  ProdutoRequest,
  RegraComissao,
  RegraComissaoRequest,
} from './types'

const situacao = (ativo: boolean) => (ativo ? 'ativar' : 'inativar')

export const catalogoApi = {
  /** Todas as categorias, inclusive inativas. */
  categorias: (signal?: AbortSignal) => requisitar<Categoria[]>('/categorias?incluirInativas=true', { signal }),

  salvarCategoria: (id: number | undefined, dados: CategoriaRequest) =>
    id
      ? requisitar<Categoria>(`/categorias/${id}`, { method: 'PUT', body: dados })
      : requisitar<Categoria>('/categorias', { method: 'POST', body: dados }),

  definirCategoriaAtiva: (id: number, ativo: boolean) =>
    requisitar<Categoria>(`/categorias/${id}/${situacao(ativo)}`, { method: 'POST' }),

  /** Só produtos ativos: os que podem ser escolhidos numa venda. */
  produtos: (signal?: AbortSignal) => requisitar<Produto[]>('/produtos', { signal }),

  todosProdutos: (signal?: AbortSignal) => requisitar<Produto[]>('/produtos?incluirInativos=true', { signal }),

  produto: (id: number, signal?: AbortSignal) => requisitar<Produto>(`/produtos/${id}`, { signal }),

  salvarProduto: (id: number | undefined, dados: ProdutoRequest) =>
    id
      ? requisitar<Produto>(`/produtos/${id}`, { method: 'PUT', body: dados })
      : requisitar<Produto>('/produtos', { method: 'POST', body: dados }),

  definirProdutoAtivo: (id: number, ativo: boolean) =>
    requisitar<Produto>(`/produtos/${id}/${situacao(ativo)}`, { method: 'POST' }),

  /** Regra de comissão vigente do produto na data; null quando não há regra. */
  regraVigente: (produtoId: number, data: DataISO, signal?: AbortSignal) =>
    requisitarOpcional<RegraComissao>(`/produtos/${produtoId}/regra-comissao-vigente${montarQuery({ data })}`, signal),

  /** Todas as regras do produto, da vigência mais recente para a mais antiga. */
  regras: (produtoId: number, signal?: AbortSignal) =>
    requisitar<RegraComissao[]>(`/produtos/${produtoId}/regras-comissao`, { signal }),

  salvarRegra: (produtoId: number, id: number | undefined, dados: RegraComissaoRequest) =>
    id
      ? requisitar<RegraComissao>(`/regras-comissao/${id}`, { method: 'PUT', body: dados })
      : requisitar<RegraComissao>(`/produtos/${produtoId}/regras-comissao`, { method: 'POST', body: dados }),

  definirRegraAtiva: (id: number, ativo: boolean) =>
    requisitar<RegraComissao>(`/regras-comissao/${id}/${situacao(ativo)}`, { method: 'POST' }),
}
