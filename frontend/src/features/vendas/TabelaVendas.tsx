import { Link } from 'react-router'
import type { Venda } from '../../api/types'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarMoeda, TRACO } from '../../lib/format'
import { STATUS_VENDA } from '../../lib/labels'
import estilos from './vendas.module.css'

/** Valores negociados presentes na venda, como vieram da API. */
export function ValoresVenda({ venda }: { venda: Venda }) {
  const partes: { rotulo: string; valor: number }[] = []
  if (venda.valorUnico !== null) partes.push({ rotulo: 'único', valor: venda.valorUnico })
  if (venda.valorAdesao !== null) partes.push({ rotulo: 'adesão', valor: venda.valorAdesao })
  if (venda.valorMensalidade !== null) partes.push({ rotulo: 'mensal', valor: venda.valorMensalidade })
  if (partes.length === 0) return <>{TRACO}</>
  return (
    <span className={estilos.valores}>
      {partes.map((p) => (
        <span key={p.rotulo}>
          <span className="num">{formatarMoeda(p.valor)}</span> <span className={estilos.valorRotulo}>{p.rotulo}</span>
        </span>
      ))}
    </span>
  )
}

interface Props {
  vendas: Venda[]
  ocupado?: boolean
  /** Oculta a coluna de cliente (quando já se está no detalhe do cliente). */
  semCliente?: boolean
}

export function TabelaVendas({ vendas, ocupado, semCliente = false }: Props) {
  const colunas: Coluna<Venda>[] = [
    {
      chave: 'venda',
      titulo: 'Venda',
      principal: true,
      render: (v) => (
        <Link to={`/vendas/${v.id}`}>
          <span className={estilos.idVenda}>#{v.id}</span> {v.produtoNome}
        </Link>
      ),
    },
    ...(semCliente
      ? []
      : [
          {
            chave: 'cliente',
            titulo: 'Cliente',
            render: (v: Venda) => <Link to={`/clientes/${v.clienteId}`}>{v.clienteNome}</Link>,
          },
        ]),
    { chave: 'status', titulo: 'Status', render: (v) => <StatusBadge rotulo={STATUS_VENDA[v.status]} /> },
    { chave: 'valores', titulo: 'Valores', alinhar: 'fim', render: (v) => <ValoresVenda venda={v} /> },
    {
      chave: 'data',
      titulo: 'Data da venda',
      alinhar: 'fim',
      render: (v) => formatarData(v.dataVenda),
    },
  ]
  return <Tabela legenda="Vendas" colunas={colunas} linhas={vendas} chaveLinha={(v) => v.id} ocupado={ocupado} />
}
