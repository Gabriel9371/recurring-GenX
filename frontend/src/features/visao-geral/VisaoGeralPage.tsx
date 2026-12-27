import { useState } from 'react'
import { useNavigate } from 'react-router'
import { Botao, BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Secao } from '../../components/Secao'
import { pluralizar } from '../../lib/format'
import { ResumoComissoes } from '../comissoes/ResumoComissoes'
import { ResumoRecorrencia } from '../contratos/ResumoRecorrencia'
import { useVendas } from '../vendas/hooks'
import { PainelVenda } from '../vendas/PainelVenda'
import { TabelaVendas } from '../vendas/TabelaVendas'
import { Atencao } from './Atencao'
import { PrimeirosPassos } from './PrimeirosPassos'
import estilos from './VisaoGeral.module.css'

const hojePorExtenso = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' }).format(
  new Date(),
)

/** Começa pelo que pede ação; depois, quanto entra e as vendas em andamento. */
export function VisaoGeralPage() {
  const navigate = useNavigate()
  const [novaAberta, setNovaAberta] = useState(false)
  const alguma = useVendas({ tamanho: 1 })
  const semVendas = alguma.data?.totalElementos === 0

  return (
    <>
      <PageHeader
        titulo={semVendas ? 'Boas-vindas' : 'Visão geral'}
        contexto={
          semVendas ? (
            'Quatro passos para começar a acompanhar suas comissões.'
          ) : (
            <span className={estilos.data}>{hojePorExtenso}</span>
          )
        }
        acoes={
          alguma.data && !semVendas ? (
            <Botao variante="primario" onClick={() => setNovaAberta(true)}>
              Nova venda
            </Botao>
          ) : null
        }
      />
      {alguma.isPending ? (
        <Carregando />
      ) : semVendas ? (
        <PrimeirosPassos aoRegistrarVenda={() => setNovaAberta(true)} />
      ) : (
        <Resumo />
      )}
      {novaAberta && (
        <PainelVenda aoFechar={() => setNovaAberta(false)} aoSalvar={(venda) => navigate(`/vendas/${venda.id}`)} />
      )}
    </>
  )
}

function Resumo() {
  const emNegociacao = useVendas({ status: 'EM_NEGOCIACAO', tamanho: 8 })
  const fechadas = useVendas({ status: 'FECHADA', tamanho: 5 })

  return (
    <>
      <Atencao />
      <div className={estilos.numeros}>
        <ResumoComissoes />
        <ResumoRecorrencia />
      </div>

      <Secao
        titulo="Vendas em negociação"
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
        titulo="Vendas fechadas recentemente"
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
          <p className={estilos.nota}>Nenhuma venda fechada ainda.</p>
        ) : (
          <TabelaVendas vendas={fechadas.data.conteudo} />
        )}
      </Secao>
    </>
  )
}
