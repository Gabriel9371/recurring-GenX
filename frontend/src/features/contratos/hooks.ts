import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { contratosApi, type PesquisaContratos } from '../../api/contratos'
import { chaves } from '../../api/queryKeys'
import type {
  AlterarStatusContratoRequest,
  AtualizarContratoRequest,
  Contrato,
  CriarContratoRequest,
  RegistrarRenovacaoRequest,
} from '../../api/types'
import { explicarErroContrato } from './erros'

// ---------------------------------------------------------------- leitura

export function useContratos(pesquisa: PesquisaContratos) {
  return useQuery({
    queryKey: chaves.contratos.lista(pesquisa),
    queryFn: ({ signal }) => contratosApi.pesquisar(pesquisa, signal),
    placeholderData: keepPreviousData,
  })
}

export function useRecorrencia() {
  return useQuery({
    queryKey: chaves.contratos.recorrencia,
    queryFn: ({ signal }) => contratosApi.recorrencia(signal),
  })
}

export function useContrato(id: number) {
  return useQuery({
    queryKey: chaves.contratos.detalhe(id),
    queryFn: ({ signal }) => contratosApi.buscar(id, signal),
    enabled: Number.isInteger(id) && id > 0,
  })
}

export function useRenovacoes(contratoId: number) {
  return useQuery({
    queryKey: chaves.contratos.renovacoes(contratoId),
    queryFn: ({ signal }) => contratosApi.renovacoes(contratoId, signal),
  })
}

export function useHistoricoContrato(contratoId: number, pagina: number) {
  const pesquisa = { pagina, tamanho: 20 }
  return useQuery({
    queryKey: chaves.contratos.historico(contratoId, pesquisa),
    queryFn: ({ signal }) => contratosApi.historico(contratoId, pesquisa, signal),
    placeholderData: keepPreviousData,
  })
}

// ---------------------------------------------------------------- escrita

/** Depois de qualquer operação: detalhe, listas, renovações, histórico e o contrato da venda. */
function useRecarregarContrato() {
  const queryClient = useQueryClient()
  return (contrato: Contrato) => {
    queryClient.setQueryData(chaves.contratos.detalhe(contrato.id), contrato)
    queryClient.setQueryData(chaves.vendas.contrato(contrato.vendaId), contrato)
    void queryClient.invalidateQueries({ queryKey: chaves.contratos.todos })
    // as comissões mensais acompanham status e mensalidade
    void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
  }
}

async function comErroExplicado<T>(chamada: Promise<T>, campoFim = 'dataFim'): Promise<T> {
  try {
    return await chamada
  } catch (erro) {
    throw explicarErroContrato(erro, campoFim)
  }
}

export type SalvarContrato =
  | { id: number; dados: AtualizarContratoRequest }
  | { id?: undefined; dados: CriarContratoRequest }

export function useSalvarContrato() {
  const recarregar = useRecarregarContrato()
  return useMutation({
    mutationFn: (entrada: SalvarContrato) =>
      comErroExplicado(
        entrada.id === undefined
          ? contratosApi.criar(entrada.dados)
          : contratosApi.atualizar(entrada.id, entrada.dados),
      ),
    onSuccess: recarregar,
  })
}

export function useAlterarStatusContrato(id: number) {
  const recarregar = useRecarregarContrato()
  return useMutation({
    mutationFn: (dados: AlterarStatusContratoRequest) => comErroExplicado(contratosApi.alterarStatus(id, dados)),
    onSuccess: recarregar,
  })
}

/** A resposta é a renovação, não o contrato: o contrato atualizado vem da nova consulta. */
export function useRenovarContrato(contrato: Contrato) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dados: Omit<RegistrarRenovacaoRequest, 'contratoId'>) =>
      comErroExplicado(contratosApi.renovar({ ...dados, contratoId: contrato.id }), 'periodoFim'),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: chaves.contratos.todos })
      void queryClient.invalidateQueries({ queryKey: chaves.vendas.contrato(contrato.vendaId) })
      void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
    },
  })
}
