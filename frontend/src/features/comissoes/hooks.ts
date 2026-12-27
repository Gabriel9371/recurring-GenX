import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { financeiroApi, type PesquisaParcelas } from '../../api/financeiro'
import { chaves } from '../../api/queryKeys'
import type { ParcelaFiltro } from '../../api/types'

export function useParcelas(pesquisa: PesquisaParcelas, habilitado = true) {
  return useQuery({
    queryKey: chaves.financeiro.parcelas(pesquisa),
    queryFn: ({ signal }) => financeiroApi.pesquisarParcelas(pesquisa, signal),
    placeholderData: keepPreviousData,
    enabled: habilitado,
  })
}

export function useTotaisParcelas(filtro: ParcelaFiltro, habilitado = true) {
  return useQuery({
    queryKey: chaves.financeiro.totais(filtro),
    queryFn: ({ signal }) => financeiroApi.totaisParcelas(filtro, signal),
    placeholderData: keepPreviousData,
    enabled: habilitado,
  })
}

export function useResumoFinanceiro() {
  return useQuery({
    queryKey: chaves.financeiro.resumo,
    queryFn: ({ signal }) => financeiroApi.resumo(signal),
  })
}
