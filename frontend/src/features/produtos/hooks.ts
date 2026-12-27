import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { catalogoApi } from '../../api/catalogo'
import { chaves } from '../../api/queryKeys'
import type { CategoriaRequest, ProdutoRequest, RegraComissaoRequest } from '../../api/types'

// ---------------------------------------------------------------- leitura

/** Todas as categorias, inclusive inativas. */
export function useCategorias() {
  return useQuery({
    queryKey: chaves.catalogo.categorias,
    queryFn: ({ signal }) => catalogoApi.categorias(signal),
  })
}

/** Todos os produtos, inclusive inativos (para vender, use useProdutos de vendas). */
export function useTodosProdutos() {
  return useQuery({
    queryKey: chaves.catalogo.todosProdutos,
    queryFn: ({ signal }) => catalogoApi.todosProdutos(signal),
  })
}

export function useProduto(id: number) {
  return useQuery({
    queryKey: chaves.catalogo.produto(id),
    queryFn: ({ signal }) => catalogoApi.produto(id, signal),
    enabled: Number.isInteger(id) && id > 0,
  })
}

export function useRegras(produtoId: number) {
  return useQuery({
    queryKey: chaves.catalogo.regras(produtoId),
    queryFn: ({ signal }) => catalogoApi.regras(produtoId, signal),
  })
}

// ---------------------------------------------------------------- escrita

/** O nome do produto aparece nas vendas e nos contratos, então eles também recarregam. */
function useRecarregarCatalogo() {
  const queryClient = useQueryClient()
  return () => {
    void queryClient.invalidateQueries({ queryKey: chaves.catalogo.todos })
    void queryClient.invalidateQueries({ queryKey: chaves.vendas.todas })
    void queryClient.invalidateQueries({ queryKey: chaves.contratos.todos })
    void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
  }
}

export function useSalvarCategoria() {
  const recarregar = useRecarregarCatalogo()
  return useMutation({
    mutationFn: ({ id, dados }: { id?: number; dados: CategoriaRequest }) => catalogoApi.salvarCategoria(id, dados),
    onSuccess: recarregar,
  })
}

export function useSalvarProduto() {
  const recarregar = useRecarregarCatalogo()
  return useMutation({
    mutationFn: ({ id, dados }: { id?: number; dados: ProdutoRequest }) => catalogoApi.salvarProduto(id, dados),
    onSuccess: recarregar,
  })
}

export function useSalvarRegra(produtoId: number) {
  const recarregar = useRecarregarCatalogo()
  return useMutation({
    mutationFn: ({ id, dados }: { id?: number; dados: RegraComissaoRequest }) =>
      catalogoApi.salvarRegra(produtoId, id, dados),
    onSuccess: recarregar,
  })
}

const DEFINIR_SITUACAO = {
  categoria: catalogoApi.definirCategoriaAtiva,
  produto: catalogoApi.definirProdutoAtivo,
  regra: catalogoApi.definirRegraAtiva,
}

export type TipoItemCatalogo = keyof typeof DEFINIR_SITUACAO

export function useDefinirSituacao(tipo: TipoItemCatalogo) {
  const recarregar = useRecarregarCatalogo()
  return useMutation({
    mutationFn: async ({ id, ativo }: { id: number; ativo: boolean }) => {
      await DEFINIR_SITUACAO[tipo](id, ativo)
    },
    onSuccess: recarregar,
  })
}
