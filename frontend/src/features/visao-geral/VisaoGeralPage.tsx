import { BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Secao } from '../../components/Secao'
import { pluralizar } from '../../lib/format'
import { ResumoComissoes } from '../comissoes/ResumoComissoes'
import { ContratosTerminando } from '../contratos/ContratosTerminando'
import { useContratos } from '../contratos/hooks'
import { ResumoRecorrencia } from '../contratos/ResumoRecorrencia'
import { TabelaContratos } from '../contratos/TabelaContratos'
import { useVendas } from '../vendas/hooks'
import { TabelaVendas } from '../vendas/TabelaVendas'
import estilos from './VisaoGeral.module.css'

const hojePorExtenso = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' }).format(
  new Date(),
)

/** Resumo das comissões e pendências montadas a partir das listagens da API. */
export function VisaoGeralPage() {
  const emNegociacao = useVendas({ status: 'EM_NEGOCIACAO', tamanho: 8 })
  const fechadas = useVendas({ status: 'FECHADA', tamanho: 5 })
  const contratosPendentes = useContratos({ status: 'PENDENTE', tamanho: 5 })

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

      <ResumoComissoes />
      <ResumoRecorrencia />
      <ContratosTerminando />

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
        acoes={
          <BotaoLink to="/contratos" variante="fantasma" compacto>
            Ver contratos
          </BotaoLink>
        }
      >
        {contratosPendentes.isPending ? (
          <Carregando />
        ) : contratosPendentes.isError ? (
          <AlertaProblema erro={contratosPendentes.error} aoTentarNovamente={() => void contratosPendentes.refetch()} />
        ) : contratosPendentes.data.conteudo.length === 0 ? (
          <p className={estilos.nota}>Nenhum contrato aguardando ativação.</p>
        ) : (
          <TabelaContratos contratos={contratosPendentes.data.conteudo} />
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
