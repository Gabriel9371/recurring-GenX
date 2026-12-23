import { CampoSelecao } from '../../components/Campos'
import { useCliente, useClientes } from './hooks'

/** Clientes da primeira página da API (até 100), mais o que estiver no filtro da URL. */
export function FiltroCliente({ clienteId, aoMudar }: { clienteId?: number; aoMudar: (id: string) => void }) {
  const clientes = useClientes({ tamanho: 100 })
  const lista = clientes.data?.conteudo ?? []
  const foraDaLista = !!clienteId && !clientes.isPending && !lista.some((c) => c.id === clienteId)
  const atual = useCliente(foraDaLista ? clienteId : 0)
  const parcial = !!clientes.data && clientes.data.totalElementos > lista.length

  return (
    <CampoSelecao
      rotulo="Cliente"
      value={clienteId ?? ''}
      onChange={(e) => aoMudar(e.target.value)}
      dica={
        clientes.isError
          ? 'Não foi possível carregar os clientes.'
          : parcial
            ? 'Lista parcial. Para outros, abra o cliente.'
            : undefined
      }
    >
      <option value="">Todos os clientes</option>
      {clienteId && !lista.some((c) => c.id === clienteId) && (
        <option value={clienteId}>{atual.data?.nome ?? `Cliente #${clienteId}`}</option>
      )}
      {lista.map((c) => (
        <option key={c.id} value={c.id}>
          {c.nome}
        </option>
      ))}
    </CampoSelecao>
  )
}
