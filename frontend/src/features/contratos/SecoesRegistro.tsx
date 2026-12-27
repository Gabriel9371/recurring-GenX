import { useState } from 'react'
import type { HistoricoContrato, Renovacao } from '../../api/types'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Paginacao } from '../../components/Paginacao'
import { Secao } from '../../components/Secao'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarDataHora, formatarMoeda, pluralizar, TRACO } from '../../lib/format'
import { descreverEvento, descreverMotivo, listarMudancas } from './apresentacao'
import estilos from './contratos.module.css'
import { useHistoricoContrato, useRenovacoes } from './hooks'

const COLUNAS_RENOVACAO: Coluna<Renovacao>[] = [
  { chave: 'numero', titulo: 'Renovação', principal: true, render: (r) => `Renovação ${r.numero}` },
  { chave: 'data', titulo: 'Data', render: (r) => <span className="num">{formatarData(r.dataRenovacao)}</span> },
  {
    chave: 'periodo',
    titulo: 'Período',
    render: (r) => (
      <span className="num">
        {r.periodoFim
          ? `${formatarData(r.periodoInicio)} a ${formatarData(r.periodoFim)}`
          : `Desde ${formatarData(r.periodoInicio)}, sem fim`}
      </span>
    ),
  },
  {
    chave: 'mensalidade',
    titulo: 'Mensalidade',
    alinhar: 'fim',
    render: (r) =>
      r.valorMensalidadeNovo === null
        ? `${formatarMoeda(r.valorMensalidadeAnterior)} (mantida)`
        : `${formatarMoeda(r.valorMensalidadeAnterior)} → ${formatarMoeda(r.valorMensalidadeNovo)}`,
  },
  { chave: 'observacao', titulo: 'Observação', render: (r) => <span className={estilos.texto}>{r.observacao ?? TRACO}</span> },
]

export function SecaoRenovacoes({ contratoId }: { contratoId: number }) {
  const renovacoes = useRenovacoes(contratoId)
  return (
    <Secao
      titulo="Renovações"
      resumo={renovacoes.data?.length ? pluralizar(renovacoes.data.length, 'renovação', 'renovações') : undefined}
    >
      {renovacoes.isPending ? (
        <Carregando />
      ) : renovacoes.isError ? (
        <AlertaProblema erro={renovacoes.error} aoTentarNovamente={() => void renovacoes.refetch()} />
      ) : renovacoes.data.length === 0 ? (
        <p className={estilos.nota}>Este contrato ainda não foi renovado.</p>
      ) : (
        <Tabela legenda="Renovações" colunas={COLUNAS_RENOVACAO} linhas={renovacoes.data} chaveLinha={(r) => r.id} />
      )}
    </Secao>
  )
}

function Mudancas({ registro }: { registro: HistoricoContrato }) {
  return (
    <ul className={estilos.mudancas}>
      {listarMudancas(registro).map((m) => (
        <li key={m.campo}>
          <span className={estilos.campo}>{m.campo}:</span>{' '}
          <span className="num">{m.de === undefined ? m.para : `${m.de} → ${m.para}`}</span>
        </li>
      ))}
    </ul>
  )
}

export function SecaoHistorico({ contratoId }: { contratoId: number }) {
  const [pagina, setPagina] = useState(0)
  const historico = useHistoricoContrato(contratoId, pagina)
  const renovacoes = useRenovacoes(contratoId)
  const colunas: Coluna<HistoricoContrato>[] = [
    {
      chave: 'evento',
      titulo: 'Evento',
      principal: true,
      render: (h) => descreverEvento(h, renovacoes.data?.find((r) => r.id === h.renovacaoId)?.numero),
    },
    { chave: 'quando', titulo: 'Quando', render: (h) => <span className="num">{formatarDataHora(h.ocorridoEm)}</span> },
    { chave: 'mudancas', titulo: 'O que mudou', render: (h) => <Mudancas registro={h} /> },
    { chave: 'motivo', titulo: 'Motivo', render: (h) => <span className={estilos.texto}>{descreverMotivo(h) ?? TRACO}</span> },
  ]
  return (
    <Secao titulo="Histórico de alterações" resumo="Do mais antigo para o mais recente">
      {historico.isPending ? (
        <Carregando />
      ) : historico.isError ? (
        <AlertaProblema erro={historico.error} aoTentarNovamente={() => void historico.refetch()} />
      ) : historico.data.conteudo.length === 0 ? (
        <p className={estilos.nota}>Nenhuma alteração registrada.</p>
      ) : (
        <>
          <Tabela
            legenda="Histórico de alterações"
            colunas={colunas}
            linhas={historico.data.conteudo}
            chaveLinha={(h) => h.id}
            ocupado={historico.isPlaceholderData}
          />
          <Paginacao pagina={historico.data} aoMudar={setPagina} singular="registro" plural="registros" />
        </>
      )}
    </Secao>
  )
}
