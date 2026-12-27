import { Link } from 'react-router'
import type { Contrato } from '../../api/types'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarMoeda } from '../../lib/format'
import { STATUS_CONTRATO } from '../../lib/labels'
import vendas from '../vendas/vendas.module.css'
import { vigenciaEncerrada } from './acoes'
import { descreverVencimento, descreverVigencia } from './apresentacao'
import estilos from './contratos.module.css'

interface Props {
  contratos: Contrato[]
  ocupado?: boolean
  /** Oculta a coluna de cliente (quando já se está no detalhe do cliente). */
  semCliente?: boolean
}

export function TabelaContratos({ contratos, ocupado, semCliente = false }: Props) {
  const colunas: Coluna<Contrato>[] = [
    {
      chave: 'contrato',
      titulo: 'Contrato',
      principal: true,
      render: (c) => (
        <Link to={`/contratos/${c.id}`}>
          <span className={vendas.idVenda}>#{c.id}</span> {c.produtoNome}
        </Link>
      ),
    },
    ...(semCliente
      ? []
      : [
          {
            chave: 'cliente',
            titulo: 'Cliente',
            render: (c: Contrato) => <Link to={`/clientes/${c.clienteId}`}>{c.clienteNome}</Link>,
          },
        ]),
    { chave: 'status', titulo: 'Status', render: (c) => <StatusBadge rotulo={STATUS_CONTRATO[c.status]} /> },
    { chave: 'mensalidade', titulo: 'Mensalidade', alinhar: 'fim', render: (c) => formatarMoeda(c.valorMensalidade) },
    { chave: 'vencimento', titulo: 'Vencimento', alinhar: 'fim', render: (c) => descreverVencimento(c.diaVencimento) },
    {
      chave: 'vigencia',
      titulo: 'Vigência',
      alinhar: 'fim',
      render: (c) => (
        <>
          {descreverVigencia(c)}
          {vigenciaEncerrada(c) && <span className={estilos.encerrada}>Vigência encerrada</span>}
        </>
      ),
    },
  ]
  return (
    <Tabela legenda="Contratos" colunas={colunas} linhas={contratos} chaveLinha={(c) => c.id} ocupado={ocupado} />
  )
}
