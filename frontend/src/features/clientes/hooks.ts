import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { clientesApi, type PesquisaClientes } from '../../api/clientes'
import { chaves } from '../../api/queryKeys'
import type { Cliente, ClienteRequest } from '../../api/types'

export function useClientes(pesquisa: PesquisaClientes) {
  return useQuery({
    queryKey: chaves.clientes.lista(pesquisa),
    queryFn: ({ signal }) => clientesApi.pesquisar(pesquisa, signal),
    placeholderData: keepPreviousData,
  })
}

export function useCliente(id: number) {
  return useQuery({
    queryKey: chaves.clientes.detalhe(id),
    queryFn: ({ signal }) => clientesApi.buscar(id, signal),
    enabled: Number.isInteger(id) && id > 0,
  })
}

function useAtualizarCache() {
  const queryClient = useQueryClient()
  return (cliente: Cliente) => {
    queryClient.setQueryData(chaves.clientes.detalhe(cliente.id), cliente)
    void queryClient.invalidateQueries({ queryKey: chaves.clientes.todos })
    // o nome do cliente aparece nas negociações, nas vendas e nos contratos
    void queryClient.invalidateQueries({ queryKey: chaves.negociacoes.todas })
    void queryClient.invalidateQueries({ queryKey: chaves.vendas.todas })
    void queryClient.invalidateQueries({ queryKey: chaves.contratos.todos })
    void queryClient.invalidateQueries({ queryKey: chaves.financeiro.todos })
  }
}

export function useSalvarCliente() {
  const atualizar = useAtualizarCache()
  return useMutation({
    mutationFn: ({ id, dados }: { id?: number; dados: ClienteRequest }) =>
      id ? clientesApi.atualizar(id, dados) : clientesApi.criar(dados),
    onSuccess: atualizar,
  })
}

export function useAlternarAtivoCliente() {
  const atualizar = useAtualizarCache()
  return useMutation({
    mutationFn: (cliente: Cliente) => (cliente.ativo ? clientesApi.inativar(cliente.id) : clientesApi.ativar(cliente.id)),
    onSuccess: atualizar,
  })
}
