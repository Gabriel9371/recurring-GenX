import { useState } from 'react'
import type { Comissao, Recebimento } from '../../api/types'
import { Botao } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarMoeda } from '../../lib/format'
import { useEstornos, useRecebimentos } from './hooks'
import { PainelEstorno } from './PaineisAcao'
import estilos from './vendas.module.css'

function EstornosDoRecebimento({ recebimento }: { recebimento: Recebimento }) {
  const temEstornos = recebimento.totalEstornado > 0
  const estornos = useEstornos(recebimento.id, temEstornos)
  if (!temEstornos) return null
  if (estornos.isPending) return <span className={estilos.textoSecundario}>Carregando estornos…</span>
  if (estornos.isError) return <AlertaProblema erro={estornos.error} titulo="Não foi possível carregar os estornos" />
  return (
    <ul className={estilos.estornos} aria-label={`Estornos do recebimento ${recebimento.id}`}>
      {estornos.data.map((e) => (
        <li key={e.id}>
          <span className={`${estilos.estornoValor} num`}>−{formatarMoeda(e.valor)}</span>
          <span className="num">{formatarData(e.dataEstorno)}</span>
          <span className={estilos.textoSecundario}>{e.motivo}</span>
        </li>
      ))}
    </ul>
  )
}

interface Props {
  comissao: Pick<Comissao, 'id' | 'status'>
  titulo?: string
}

export function SecaoRecebimentos({ comissao, titulo = 'O que você já recebeu' }: Props) {
  const recebimentos = useRecebimentos(comissao.id)
  const [estornando, setEstornando] = useState<Recebimento | null>(null)

  const temEstorno = recebimentos.data?.some((r) => r.totalEstornado > 0) ?? false

  const colunas: Coluna<Recebimento>[] = [
    {
      chave: 'recebimento',
      titulo: 'Recebimento',
      principal: true,
      render: (r) => (
        <span className={estilos.recebimento}>
          <span>
            <span className="num">{formatarData(r.dataRecebimento)}</span>
            <span className={estilos.textoSecundario}> na parcela {r.parcelaNumero}</span>
          </span>
          {r.observacao && <span className={estilos.textoSecundario}>{r.observacao}</span>}
          <EstornosDoRecebimento recebimento={r} />
        </span>
      ),
    },
    { chave: 'valor', titulo: 'Valor recebido', alinhar: 'fim', render: (r) => formatarMoeda(r.valor) },
    ...(temEstorno
      ? [
          {
            chave: 'estornado',
            titulo: 'Estornado',
            alinhar: 'fim' as const,
            render: (r: Recebimento) => formatarMoeda(r.totalEstornado),
          },
          {
            chave: 'liquido',
            titulo: 'Ficou com você',
            alinhar: 'fim' as const,
            render: (r: Recebimento) => formatarMoeda(r.valorLiquido),
          },
        ]
      : []),
    {
      chave: 'acao',
      titulo: 'Ação',
      alinhar: 'fim',
      render: (r) =>
        r.valorLiquido > 0 ? (
          <Botao variante="fantasma" compacto onClick={() => setEstornando(r)}>
            Estornar
          </Botao>
        ) : null,
    },
  ]

  return (
    <Secao titulo={titulo}>
      {recebimentos.isPending ? (
        <Carregando />
      ) : recebimentos.isError ? (
        <AlertaProblema erro={recebimentos.error} aoTentarNovamente={() => void recebimentos.refetch()} />
      ) : recebimentos.data.length === 0 ? (
        <p className={estilos.nota}>
          Nenhum recebimento registrado.
          {comissao.status === 'ATIVA' && ' Quando o dinheiro cair, registre na parcela correspondente.'}
        </p>
      ) : (
        <Tabela
          legenda="Recebimentos da comissão"
          colunas={colunas}
          linhas={[...recebimentos.data].sort((a, b) => a.dataRecebimento.localeCompare(b.dataRecebimento) || a.id - b.id)}
          chaveLinha={(r) => r.id}
        />
      )}
      {estornando && <PainelEstorno recebimento={estornando} aoFechar={() => setEstornando(null)} />}
    </Secao>
  )
}
