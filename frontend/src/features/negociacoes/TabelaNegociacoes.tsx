import { Link } from 'react-router'
import type { Negociacao } from '../../api/types'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, pluralizar } from '../../lib/format'
import { useVendas } from '../vendas/hooks'
import estilos from './negociacoes.module.css'

/**
 * Quantidade de vendas vinculadas. A listagem de negociações não traz esse
 * número, então ele vem do total da pesquisa de vendas filtrada pela negociação.
 */
function TotalVendas({ negociacaoId }: { negociacaoId: number }) {
  const vendas = useVendas({ negociacaoId, tamanho: 1 })
  if (vendas.isPending) return <span className={estilos.semVendas}>…</span>
  if (vendas.isError) return <span className={estilos.semVendas}>Indisponível</span>
  const total = vendas.data.totalElementos
  if (total === 0) return <span className={estilos.semVendas}>Nenhuma</span>
  return <>{pluralizar(total, 'venda', 'vendas')}</>
}

interface Props {
  negociacoes: Negociacao[]
  ocupado?: boolean
  /** Oculta a coluna de cliente (quando já se está no detalhe do cliente). */
  semCliente?: boolean
}

export function TabelaNegociacoes({ negociacoes, ocupado, semCliente = false }: Props) {
  const colunas: Coluna<Negociacao>[] = [
    {
      chave: 'titulo',
      titulo: 'Título',
      principal: true,
      render: (n) => <Link to={`/negociacoes/${n.id}`}>{n.titulo}</Link>,
    },
    ...(semCliente
      ? []
      : [
          {
            chave: 'cliente',
            titulo: 'Cliente',
            render: (n: Negociacao) => <Link to={`/clientes/${n.clienteId}`}>{n.clienteNome}</Link>,
          },
        ]),
    { chave: 'vendas', titulo: 'Vendas', alinhar: 'fim', render: (n) => <TotalVendas negociacaoId={n.id} /> },
    { chave: 'inicio', titulo: 'Início', alinhar: 'fim', render: (n) => formatarData(n.dataInicio) },
  ]
  return (
    <Tabela legenda="Negociações" colunas={colunas} linhas={negociacoes} chaveLinha={(n) => n.id} ocupado={ocupado} />
  )
}
