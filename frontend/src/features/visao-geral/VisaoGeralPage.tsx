import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { contratosApi } from '../../api/contratos'
import type { Contrato } from '../../api/types'
import { BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Secao } from '../../components/Secao'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarMoeda, pluralizar } from '../../lib/format'
import { useVendas } from '../vendas/hooks'
import { TabelaVendas } from '../vendas/TabelaVendas'
import estilos from './VisaoGeral.module.css'

const hojePorExtenso = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' }).format(
  new Date(),
)

const COLUNAS_CONTRATO: Coluna<Contrato>[] = [
  {
    chave: 'contrato',
    titulo: 'Contrato',
    principal: true,
    render: (c) => (
      <Link to={`/vendas/${c.vendaId}`}>
        #{c.id} {c.produtoNome}
      </Link>
    ),
  },
  { chave: 'cliente', titulo: 'Cliente', render: (c) => <Link to={`/clientes/${c.clienteId}`}>{c.clienteNome}</Link> },
  { chave: 'mensal', titulo: 'Mensalidade', alinhar: 'fim', render: (c) => formatarMoeda(c.valorMensalidade) },
  { chave: 'inicio', titulo: 'Início', alinhar: 'fim', render: (c) => formatarData(c.dataInicio) },
]

/**
 * Pendências montadas a partir das listagens existentes da API.
 * A API não tem endpoint de resumo, então não há totais globais aqui.
 */
export function VisaoGeralPage() {
  const emNegociacao = useVendas({ status: 'EM_NEGOCIACAO', tamanho: 8 })
  const fechadas = useVendas({ status: 'FECHADA', tamanho: 5 })
  const contratosPendentes = useQuery({
    queryKey: ['contratos', 'lista', { status: 'PENDENTE', tamanho: 5 }],
    queryFn: ({ signal }) => contratosApi.pesquisar({ status: 'PENDENTE', tamanho: 5 }, signal),
  })

  return (
    <>
      <PageHeader
        titulo="Visão geral"
        contexto={<span className={estilos.data}>{hojePorExtenso}</span>}
        acoes={
          <BotaoLink to="/vendas" variante="primario">
            Ir para vendas
          </BotaoLink>
        }
      />

      <Secao
        titulo="Em negociação"
        resumo={emNegociacao.data && pluralizar(emNegociacao.data.totalElementos, 'venda aguardando', 'vendas aguardando')}
        acoes={
          emNegociacao.data && emNegociacao.data.totalElementos > emNegociacao.data.conteudo.length ? (
            <BotaoLink to="/vendas?status=EM_NEGOCIACAO" variante="fantasma" compacto>
              Ver todas
            </BotaoLink>
          ) : null
        }
      >
        {emNegociacao.isPending ? (
          <Carregando />
        ) : emNegociacao.isError ? (
          <AlertaProblema erro={emNegociacao.error} aoTentarNovamente={() => void emNegociacao.refetch()} />
        ) : emNegociacao.data.conteudo.length === 0 ? (
          <p className={estilos.nota}>Nenhuma venda em negociação.</p>
        ) : (
          <TabelaVendas vendas={emNegociacao.data.conteudo} />
        )}
      </Secao>

      <Secao
        titulo="Contratos pendentes"
        resumo={contratosPendentes.data && pluralizar(contratosPendentes.data.totalElementos, 'contrato', 'contratos')}
      >
        {contratosPendentes.isPending ? (
          <Carregando />
        ) : contratosPendentes.isError ? (
          <AlertaProblema erro={contratosPendentes.error} aoTentarNovamente={() => void contratosPendentes.refetch()} />
        ) : contratosPendentes.data.conteudo.length === 0 ? (
          <p className={estilos.nota}>Nenhum contrato aguardando ativação.</p>
        ) : (
          <Tabela
            legenda="Contratos pendentes"
            colunas={COLUNAS_CONTRATO}
            linhas={contratosPendentes.data.conteudo}
            chaveLinha={(c) => c.id}
          />
        )}
      </Secao>

      <Secao
        titulo="Fechadas recentemente"
        acoes={
          <BotaoLink to="/vendas?status=FECHADA" variante="fantasma" compacto>
            Ver fechadas
          </BotaoLink>
        }
      >
        {fechadas.isPending ? (
          <Carregando />
        ) : fechadas.isError ? (
          <AlertaProblema erro={fechadas.error} aoTentarNovamente={() => void fechadas.refetch()} />
        ) : fechadas.data.conteudo.length === 0 ? (
          <p className={estilos.nota}>Nenhuma venda fechada ainda. A régua de parcelas aparece no detalhe de cada venda fechada.</p>
        ) : (
          <TabelaVendas vendas={fechadas.data.conteudo} />
        )}
      </Secao>
    </>
  )
}
