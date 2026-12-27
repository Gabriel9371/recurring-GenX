import { Link } from 'react-router'
import { useNegociacao } from './hooks'

/** Link para a negociação; mostra só o número enquanto o título não chega. */
export function LinkNegociacao({ id }: { id: number }) {
  const negociacao = useNegociacao(id)
  return <Link to={`/negociacoes/${id}`}>{negociacao.data?.titulo ?? `#${id}`}</Link>
}
