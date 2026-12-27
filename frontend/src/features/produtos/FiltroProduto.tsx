import { CampoSelecao } from '../../components/Campos'
import { useTodosProdutos } from './hooks'

/** Todos os produtos: os inativos também têm vendas para consultar. */
export function FiltroProduto({ produtoId, aoMudar }: { produtoId?: number; aoMudar: (id: string) => void }) {
  const produtos = useTodosProdutos()
  const lista = produtos.data ?? []

  return (
    <CampoSelecao
      rotulo="Produto"
      value={produtoId ?? ''}
      onChange={(e) => aoMudar(e.target.value)}
      dica={produtos.isError ? 'Não foi possível carregar os produtos.' : undefined}
    >
      <option value="">Todos os produtos</option>
      {produtoId && !lista.some((p) => p.id === produtoId) && (
        <option value={produtoId}>{`Produto #${produtoId}`}</option>
      )}
      {lista.map((p) => (
        <option key={p.id} value={p.id}>
          {p.nome}
          {p.ativo ? '' : ' (inativo)'}
        </option>
      ))}
    </CampoSelecao>
  )
}
