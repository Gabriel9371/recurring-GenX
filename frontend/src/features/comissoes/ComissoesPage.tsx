import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import type { FiltroSituacaoParcela, ParcelaCarteira } from '../../api/types'
import { BarraFiltros } from '../../components/BarraFiltros'
import { Botao } from '../../components/Botao'
import { CampoSelecao, CampoTexto } from '../../components/Campos'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Paginacao } from '../../components/Paginacao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarMoeda } from '../../lib/format'
import { FILTRO_SITUACAO, PARCELA_ATRASADA, SITUACAO_PARCELA } from '../../lib/labels'
import { lerInteiro } from '../../lib/useAtrasado'
import { FiltroCliente } from '../clientes/FiltroCliente'
import { RecebimentoDaParcela } from '../vendas/RecebimentoDaParcela'
import estilos from './comissoes.module.css'
import { useParcelas, useTotaisParcelas } from './hooks'
import { Numeros } from './Numeros'

const DATA_VALIDA = /^\d{4}-\d{2}-\d{2}$/
const SITUACOES = Object.keys(FILTRO_SITUACAO) as FiltroSituacaoParcela[]
const TODAS = 'TODAS'

/** Adesão e mensal da mesma venda caem no mesmo dia: só a data não distingue as parcelas. */
function nomeParcela(p: ParcelaCarteira) {
  return p.mensal ? 'Mensal' : `${p.numero} de ${p.totalParcelas}`
}

/** Parcelas de comissão de todas as vendas. Sem filtro na URL, mostra o que falta receber. */
export function ComissoesPage() {
  const [parametros, setParametros] = useSearchParams()
  const [recebendo, setRecebendo] = useState<ParcelaCarteira | null>(null)

  const situacaoUrl = parametros.get('situacao')
  const situacao =
    situacaoUrl === TODAS ? undefined : (SITUACOES.find((s) => s === situacaoUrl) ?? 'A_RECEBER')
  const clienteId = lerInteiro(parametros.get('cliente')) || undefined
  const de = parametros.get('de') ?? ''
  const ate = parametros.get('ate') ?? ''
  const intervaloInvalido = DATA_VALIDA.test(de) && DATA_VALIDA.test(ate) && ate < de

  const filtro = {
    situacao,
    clienteId,
    dataPrevistaDe: DATA_VALIDA.test(de) ? de : undefined,
    dataPrevistaAte: DATA_VALIDA.test(ate) ? ate : undefined,
  }
  const consulta = useParcelas(
    { ...filtro, pagina: lerInteiro(parametros.get('pagina')), tamanho: 20 },
    !intervaloInvalido,
  )
  const totais = useTotaisParcelas(filtro, !intervaloInvalido)

  function atualizar(chave: string, valor: string) {
    setParametros((atuais) => {
      const novos = new URLSearchParams(atuais)
      if (valor) novos.set(chave, valor)
      else novos.delete(chave)
      if (chave !== 'pagina') novos.delete('pagina')
      return novos
    })
  }

  // ao receber a última parcela da última página, volta para a que ainda existe
  const ultimaPagina = Math.max((consulta.data?.totalPaginas ?? 1) - 1, 0)
  const alemDoFim = !!consulta.data && consulta.data.conteudo.length === 0 && consulta.data.totalElementos > 0

  const colunas: Coluna<ParcelaCarteira>[] = [
    { chave: 'prevista', titulo: 'Prevista', principal: true, render: (p) => formatarData(p.dataPrevista) },
    {
      chave: 'venda',
      titulo: 'Venda',
      render: (p) => (
        <Link to={`/vendas/${p.vendaId}`}>
          #{p.vendaId} {p.produtoNome}
        </Link>
      ),
    },
    {
      chave: 'cliente',
      titulo: 'Cliente',
      render: (p) => <Link to={`/clientes/${p.clienteId}`}>{p.clienteNome}</Link>,
    },
    { chave: 'parcela', titulo: 'Parcela', render: nomeParcela },
    { chave: 'valor', titulo: 'Valor', alinhar: 'fim', render: (p) => formatarMoeda(p.valor) },
    { chave: 'recebido', titulo: 'Recebido', alinhar: 'fim', render: (p) => formatarMoeda(p.valorRecebido) },
    { chave: 'saldo', titulo: 'Falta receber', alinhar: 'fim', render: (p) => formatarMoeda(p.saldo) },
    {
      chave: 'situacao',
      titulo: 'Situação',
      render: (p) => <StatusBadge rotulo={p.atrasada ? PARCELA_ATRASADA : SITUACAO_PARCELA[p.situacao]} />,
    },
    {
      chave: 'acoes',
      titulo: 'Ações',
      render: (p) =>
        p.saldo > 0 ? (
          <Botao
            variante="fantasma"
            compacto
            aria-label={`Receber parcela ${nomeParcela(p)} de ${formatarData(p.dataPrevista)}, venda ${p.vendaId}`}
            onClick={() => setRecebendo(p)}
          >
            Receber
          </Botao>
        ) : null,
    },
  ]

  const filtrando = parametros.size > 0

  return (
    <>
      <PageHeader titulo="Comissões a receber" />

      <BarraFiltros rotulo="Filtrar comissões">
        <CampoSelecao
          rotulo="Situação"
          value={situacao ?? TODAS}
          onChange={(e) => atualizar('situacao', e.target.value === 'A_RECEBER' ? '' : e.target.value)}
        >
          {SITUACOES.map((s) => (
            <option key={s} value={s}>
              {FILTRO_SITUACAO[s]}
            </option>
          ))}
          <option value={TODAS}>Todas</option>
        </CampoSelecao>
        <FiltroCliente clienteId={clienteId} aoMudar={(id) => atualizar('cliente', id)} />
        <CampoTexto rotulo="Previstas de" type="date" value={de} onChange={(e) => atualizar('de', e.target.value)} />
        <CampoTexto
          rotulo="até"
          type="date"
          value={ate}
          onChange={(e) => atualizar('ate', e.target.value)}
          erro={intervaloInvalido ? 'A data final precisa ser igual ou posterior à inicial.' : undefined}
        />
      </BarraFiltros>

      {intervaloInvalido ? null : consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <AlertaProblema erro={consulta.error} aoTentarNovamente={() => void consulta.refetch()} />
      ) : consulta.data.totalElementos === 0 ? (
        filtrando ? (
          <EstadoVazio
            titulo="Nenhuma parcela com esses filtros."
            acao={<Botao onClick={() => setParametros({})}>Limpar filtros</Botao>}
          />
        ) : (
          <EstadoVazio titulo="Nada a receber.">
            <p>As parcelas aparecem aqui quando você fecha uma venda ou ativa um contrato com comissão mensal.</p>
          </EstadoVazio>
        )
      ) : (
        <>
          <div className={estilos.totais}>
            {totais.isError ? (
              <AlertaProblema erro={totais.error} aoTentarNovamente={() => void totais.refetch()} />
            ) : (
              <Numeros
                itens={[
                  { termo: 'Falta receber', valor: formatarMoeda(totais.data?.saldo) },
                  { termo: 'Já recebido', valor: formatarMoeda(totais.data?.valorRecebido) },
                  { termo: 'Valor das parcelas', valor: formatarMoeda(totais.data?.valor) },
                ]}
              />
            )}
          </div>
          {alemDoFim ? (
            <EstadoVazio
              titulo="Esta página não tem mais parcelas."
              acao={
                <Botao onClick={() => atualizar('pagina', ultimaPagina > 0 ? String(ultimaPagina) : '')}>
                  Ir para a última página
                </Botao>
              }
            />
          ) : (
            <Tabela
              legenda="Parcelas de comissão"
              colunas={colunas}
              linhas={consulta.data.conteudo}
              chaveLinha={(p) => p.parcelaId}
              ocupado={consulta.isPlaceholderData}
            />
          )}
          <Paginacao
            pagina={consulta.data}
            aoMudar={(p) => atualizar('pagina', p > 0 ? String(p) : '')}
            singular="parcela"
            plural="parcelas"
          />
        </>
      )}

      {recebendo && (
        <RecebimentoDaParcela
          parcela={{
            id: recebendo.parcelaId,
            numero: recebendo.numero,
            valor: recebendo.valor,
            dataPrevistaPagamento: recebendo.dataPrevista,
          }}
          totalParcelas={recebendo.totalParcelas}
          aoFechar={() => setRecebendo(null)}
        />
      )}
    </>
  )
}
