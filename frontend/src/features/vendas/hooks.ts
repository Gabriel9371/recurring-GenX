import { keepPreviousData, useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { catalogoApi } from '../../api/catalogo'
import { financeiroApi } from '../../api/financeiro'
import { negociacoesApi } from '../../api/negociacoes'
import { chaves } from '../../api/queryKeys'
import type {
  CancelamentoRequest,
  FecharVendaRequest,
  ParcelaComissao,
  RegistrarEstornoRequest,
  RegistrarRecebimentoRequest,
  SituacaoParcela,
  Venda,
  VendaRequest,
} from '../../api/types'
import { vendasApi, type PesquisaVendas } from '../../api/vendas'

// ---------------------------------------------------------------- leitura

export function useVendas(pesquisa: PesquisaVendas, habilitado = true) {
  return useQuery({
    queryKey: chaves.vendas.lista(pesquisa),
    queryFn: ({ signal }) => vendasApi.pesquisar(pesquisa, signal),
    placeholderData: keepPreviousData,
    enabled: habilitado,
  })
}

export function useVenda(id: number) {
  return useQuery({
    queryKey: chaves.vendas.detalhe(id),
    queryFn: ({ signal }) => vendasApi.buscar(id, signal),
    enabled: Number.isInteger(id) && id > 0,
  })
}

/** Comissão da venda (null se não houver). Só consulta vendas que já foram fechadas. */
export function useComissaoDaVenda(venda: Venda | undefined) {
  const temComissaoPossivel = !!venda && venda.dataFechamento !== null
  return useQuery({
    queryKey: chaves.vendas.comissao(venda?.id ?? 0),
    queryFn: ({ signal }) => vendasApi.comissao(venda!.id, signal),
    enabled: temComissaoPossivel,
  })
}

export function useComissoesMensais(vendaId: number, habilitado: boolean) {
  return useQuery({
    queryKey: chaves.financeiro.mensais(vendaId),
    queryFn: ({ signal }) => vendasApi.comissoesMensais(vendaId, signal),
    enabled: habilitado,
  })
}

export function useContratoDaVenda(venda: Venda | undefined) {
  return useQuery({
    queryKey: chaves.vendas.contrato(venda?.id ?? 0),
    queryFn: ({ signal }) => vendasApi.contrato(venda!.id, signal),
    enabled: !!venda && venda.dataFechamento !== null,
  })
}

/** Situação de cada parcela, consultada na API, indexada pelo id da parcela. */
export function useSituacoesParcelas(parcelas: ParcelaComissao[]) {
  return useQueries({
    queries: parcelas.map((p) => ({
      queryKey: chaves.financeiro.situacao(p.id),
      queryFn: ({ signal }: { signal: AbortSignal }) => financeiroApi.situacaoParcela(p.id, signal),
    })),
    combine: (resultados) => {
      const situacoes: Record<number, SituacaoParcela | undefined> = {}
      resultados.forEach((r, i) => {
        situacoes[parcelas[i].id] = r.data
      })
      return {
        situacoes,
        erro: resultados.find((r) => r.isError)?.error ?? null,
        carregando: resultados.some((r) => r.isPending),
      }
    },
  })
}

export function useRecebimentos(comissaoId: number | undefined) {
  return useQuery({
    queryKey: chaves.financeiro.recebimentos(comissaoId ?? 0),
    queryFn: ({ signal }) => financeiroApi.recebimentosDaComissao(comissaoId!, signal),
    enabled: !!comissaoId,
  })
}

export function useEstornos(recebimentoId: number, habilitado: boolean) {
  return useQuery({
    queryKey: chaves.financeiro.estornos(recebimentoId),
    queryFn: ({ signal }) => financeiroApi.estornosDoRecebimento(recebimentoId, signal),
    enabled: habilitado,
  })
}

export function useProdutos() {
  return useQuery({
    queryKey: chaves.catalogo.produtos,
    queryFn: ({ signal }) => catalogoApi.produtos(signal),
    staleTime: 5 * 60_000,
  })
}

export function useRegraVigente(produtoId: number | undefined, data: string | undefined) {
  return useQuery({
    queryKey: chaves.catalogo.regraVigente(produtoId ?? 0, data ?? ''),
    queryFn: ({ signal }) => catalogoApi.regraVigente(produtoId!, data!, signal),
    enabled: !!produtoId && !!data && /^\d{4}-\d{2}-\d{2}$/.test(data),
  })
}

export function useNegociacoesDoCliente(clienteId: number | undefined) {
  return useQuery({
    queryKey: chaves.negociacoes.lista({ clienteId, tamanho: 100 }),
    queryFn: ({ signal }) => negociacoesApi.pesquisar({ clienteId, tamanho: 100 }, signal),
    enabled: !!clienteId,
  })
}

// ---------------------------------------------------------------- escrita

/** Depois de qualquer operação na venda, recarrega a venda e o que depende dela. */
function useRecarregarVenda() {
  const queryClient = useQueryClient()
  return (venda: Venda) => {
    queryClient.setQueryData(chaves.vendas.detalhe(venda.id), venda)
    void queryClient.invalidateQueries({ queryKey: chaves.vendas.todas })
    void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
  }
}

export function useSalvarVenda() {
  const recarregar = useRecarregarVenda()
  return useMutation({
    mutationFn: ({ id, dados }: { id?: number; dados: VendaRequest }) =>
      id ? vendasApi.atualizar(id, dados) : vendasApi.criar(dados),
    onSuccess: recarregar,
  })
}

export function useAtualizarObservacao(id: number) {
  const recarregar = useRecarregarVenda()
  return useMutation({
    mutationFn: (observacao: string | null) => vendasApi.atualizarObservacao(id, observacao),
    onSuccess: recarregar,
  })
}

export function useFecharVenda(id: number) {
  const recarregar = useRecarregarVenda()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dados: FecharVendaRequest) => vendasApi.fechar(id, dados),
    onSuccess: ({ venda, comissao }) => {
      queryClient.setQueryData(chaves.vendas.comissao(id), comissao)
      recarregar(venda)
    },
  })
}

export function usePerderVenda(id: number) {
  const recarregar = useRecarregarVenda()
  return useMutation({ mutationFn: () => vendasApi.perder(id), onSuccess: recarregar })
}

export function useCancelarVenda(id: number) {
  const recarregar = useRecarregarVenda()
  return useMutation({
    mutationFn: (dados: CancelamentoRequest) => vendasApi.cancelar(id, dados),
    onSuccess: recarregar,
  })
}

export function useCancelarComissao(vendaId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ comissaoId, dados }: { comissaoId: number; dados: CancelamentoRequest }) =>
      financeiroApi.cancelarComissao(comissaoId, dados),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: chaves.vendas.comissao(vendaId) })
      void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
    },
  })
}

function useRecarregarFinanceiro() {
  const queryClient = useQueryClient()
  return () => {
    void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
  }
}

export function useRegistrarRecebimento() {
  const recarregar = useRecarregarFinanceiro()
  return useMutation({
    mutationFn: (dados: RegistrarRecebimentoRequest) => financeiroApi.registrarRecebimento(dados),
    onSuccess: recarregar,
  })
}

export function useRegistrarEstorno() {
  const recarregar = useRecarregarFinanceiro()
  return useMutation({
    mutationFn: (dados: RegistrarEstornoRequest) => financeiroApi.registrarEstorno(dados),
    onSuccess: recarregar,
  })
}
