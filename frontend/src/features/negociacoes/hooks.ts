import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { negociacoesApi, type PesquisaNegociacoes } from '../../api/negociacoes'
import { chaves } from '../../api/queryKeys'
import type { AtualizarNegociacaoRequest, CriarNegociacaoRequest } from '../../api/types'

export function useNegociacoes(pesquisa: PesquisaNegociacoes) {
  return useQuery({
    queryKey: chaves.negociacoes.lista(pesquisa),
    queryFn: ({ signal }) => negociacoesApi.pesquisar(pesquisa, signal),
    placeholderData: keepPreviousData,
  })
}

export function useNegociacao(id: number) {
  return useQuery({
    queryKey: chaves.negociacoes.detalhe(id),
    queryFn: ({ signal }) => negociacoesApi.buscar(id, signal),
    enabled: Number.isInteger(id) && id > 0,
  })
}

export function useVendasDaNegociacao(id: number) {
  return useQuery({
    queryKey: chaves.vendas.daNegociacao(id),
    queryFn: ({ signal }) => negociacoesApi.vendas(id, signal),
  })
}

/** O cliente só vai na criação: a API não permite trocá-lo depois. */
export type SalvarNegociacao =
  | { id: number; dados: AtualizarNegociacaoRequest }
  | { id?: undefined; dados: CriarNegociacaoRequest }

export function useSalvarNegociacao() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (entrada: SalvarNegociacao) =>
      entrada.id === undefined
        ? negociacoesApi.criar(entrada.dados)
        : negociacoesApi.atualizar(entrada.id, entrada.dados),
    onSuccess: (negociacao) => {
      queryClient.setQueryData(chaves.negociacoes.detalhe(negociacao.id), negociacao)
      void queryClient.invalidateQueries({ queryKey: chaves.negociacoes.todas })
    },
  })
}

export function useVincularVenda(negociacaoId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (vendaId: number) => negociacoesApi.vincularVenda(negociacaoId, vendaId),
    onSuccess: (venda) => {
      queryClient.setQueryData(chaves.vendas.detalhe(venda.id), venda)
      void queryClient.invalidateQueries({ queryKey: chaves.vendas.todas })
    },
  })
}
