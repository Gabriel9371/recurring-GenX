import { useState } from 'react'
import { Link, useParams } from 'react-router'
import type { Negociacao } from '../../api/types'
import { Botao } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { ListaDados, Secao } from '../../components/Secao'
import { formatarData, formatarDataHora, pluralizar } from '../../lib/format'
import { TabelaVendas } from '../vendas/TabelaVendas'
import { useNegociacao, useVendasDaNegociacao } from './hooks'
import estilos from './negociacoes.module.css'
import { PainelNegociacao } from './PainelNegociacao'
import { PainelVincularVenda } from './PainelVincularVenda'

const VOLTAR = { para: '/negociacoes', texto: 'Negociações' }

export function NegociacaoDetalhePage() {
  const id = Number(useParams().id)
  const negociacao = useNegociacao(id)

  if (!Number.isInteger(id) || id <= 0) {
    return (
      <>
        <PageHeader titulo="Negociação não encontrada" voltar={VOLTAR} />
        <EstadoVazio titulo="O endereço não indica uma negociação válida." />
      </>
    )
  }
  if (negociacao.isPending) {
    return (
      <>
        <PageHeader titulo="Negociação" voltar={VOLTAR} />
        <Carregando />
      </>
    )
  }
  if (negociacao.isError) {
    return (
      <>
        <PageHeader titulo="Negociação" voltar={VOLTAR} />
        <AlertaProblema erro={negociacao.error} aoTentarNovamente={() => void negociacao.refetch()} />
      </>
    )
  }
  // a chave reinicia os painéis ao navegar de uma negociação para outra
  return <DetalheNegociacao key={negociacao.data.id} negociacao={negociacao.data} />
}

function DetalheNegociacao({ negociacao }: { negociacao: Negociacao }) {
  const [painel, setPainel] = useState<'editar' | 'vincular' | null>(null)
  const vendas = useVendasDaNegociacao(negociacao.id)
  const linkCliente = <Link to={`/clientes/${negociacao.clienteId}`}>{negociacao.clienteNome}</Link>

  return (
    <>
      <PageHeader
        voltar={VOLTAR}
        titulo={negociacao.titulo}
        contexto={
          <>
            <span className="num">Negociação #{negociacao.id}</span>
            {linkCliente}
            <span>Iniciada em {formatarData(negociacao.dataInicio)}</span>
          </>
        }
        acoes={
          <>
            <Botao onClick={() => setPainel('editar')}>Editar</Botao>
            <Botao variante="primario" onClick={() => setPainel('vincular')}>
              Vincular venda
            </Botao>
          </>
        }
      />

      <Secao titulo="Dados da negociação">
        <ListaDados
          itens={[
            { termo: 'Cliente', valor: linkCliente },
            { termo: 'Data de início', valor: formatarData(negociacao.dataInicio), numerico: true },
            { termo: 'Criada em', valor: formatarDataHora(negociacao.criadoEm), numerico: true },
            { termo: 'Última alteração', valor: formatarDataHora(negociacao.atualizadoEm), numerico: true },
            {
              termo: 'Descrição',
              largo: true,
              valor: <span className={estilos.descricao}>{negociacao.descricao ?? 'Sem descrição.'}</span>,
            },
          ]}
        />
      </Secao>

      <Secao
        titulo="Vendas"
        resumo={vendas.data?.length ? pluralizar(vendas.data.length, 'venda vinculada', 'vendas vinculadas') : undefined}
      >
        {vendas.isPending ? (
          <Carregando />
        ) : vendas.isError ? (
          <AlertaProblema erro={vendas.error} aoTentarNovamente={() => void vendas.refetch()} />
        ) : vendas.data.length === 0 ? (
          <EstadoVazio titulo="Nenhuma venda vinculada.">
            <p>Vincule vendas deste cliente que ainda estejam em negociação.</p>
          </EstadoVazio>
        ) : (
          <TabelaVendas vendas={vendas.data} semCliente />
        )}
      </Secao>

      {painel === 'editar' && <PainelNegociacao aoFechar={() => setPainel(null)} negociacao={negociacao} />}
      {painel === 'vincular' && <PainelVincularVenda aoFechar={() => setPainel(null)} negociacao={negociacao} />}
    </>
  )
}
