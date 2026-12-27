import { useState } from 'react'
import type { ComissaoMensal, Venda } from '../../api/types'
import { Botao } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarMoeda } from '../../lib/format'
import { SITUACAO_PARCELA, STATUS_COMISSAO } from '../../lib/labels'
import { useCancelarComissao, useComissoesMensais, useSituacoesParcelas } from './hooks'
import { PainelCancelamento, PainelRecebimento } from './PaineisAcao'
import { SecaoRecebimentos } from './SecaoRecebimentos'
import estilos from './vendas.module.css'

function situacao(mes: ComissaoMensal) {
  if (mes.status === 'CANCELADA') return STATUS_COMISSAO.CANCELADA
  if (mes.valorRecebido >= mes.valor) return SITUACAO_PARCELA.QUITADA
  return mes.valorRecebido > 0 ? SITUACAO_PARCELA.PARCIALMENTE_RECEBIDA : SITUACAO_PARCELA.EM_ABERTO
}

/** Comissão de cada mês do contrato. A API gera os meses sozinha enquanto ele estiver ativo. */
export function SecaoComissoesMensais({ venda }: { venda: Venda }) {
  const mensais = useComissoesMensais(venda.id, true)
  const cancelar = useCancelarComissao(venda.id)
  const [recebendo, setRecebendo] = useState<ComissaoMensal | null>(null)
  const [cancelando, setCancelando] = useState<ComissaoMensal | null>(null)
  const [detalhado, setDetalhado] = useState<number | null>(null)
  const mesDetalhado = mensais.data?.find((m) => m.comissaoId === detalhado)

  const colunas: Coluna<ComissaoMensal>[] = [
    { chave: 'prevista', titulo: 'Prevista', principal: true, render: (m) => formatarData(m.dataPrevista) },
    { chave: 'base', titulo: 'Mensalidade', alinhar: 'fim', render: (m) => formatarMoeda(m.valorBase) },
    { chave: 'valor', titulo: 'Comissão', alinhar: 'fim', render: (m) => formatarMoeda(m.valor) },
    { chave: 'recebido', titulo: 'Recebido', alinhar: 'fim', render: (m) => formatarMoeda(m.valorRecebido) },
    { chave: 'situacao', titulo: 'Situação', render: (m) => <StatusBadge rotulo={situacao(m)} /> },
    {
      chave: 'acoes',
      titulo: 'Ações',
      render: (m) => {
        const mes = formatarData(m.dataPrevista)
        const ativa = m.status === 'ATIVA'
        return (
          <span className={estilos.acoesMes}>
            {ativa && m.valorRecebido < m.valor && (
              <Botao
                variante="fantasma"
                compacto
                aria-label={`Registrar recebimento de ${mes}`}
                onClick={() => setRecebendo(m)}
              >
                Receber
              </Botao>
            )}
            <Botao
              variante="fantasma"
              compacto
              aria-expanded={detalhado === m.comissaoId}
              aria-label={`Recebimentos de ${mes}`}
              onClick={() => setDetalhado(detalhado === m.comissaoId ? null : m.comissaoId)}
            >
              Recebimentos
            </Botao>
            {ativa && m.valorRecebido === 0 && (
              <Botao
                variante="fantasma"
                compacto
                aria-label={`Cancelar comissão de ${mes}`}
                onClick={() => setCancelando(m)}
              >
                Cancelar
              </Botao>
            )}
          </span>
        )
      },
    },
  ]

  return (
    <>
      <Secao titulo="Comissão mensal">
        {mensais.isPending ? (
          <Carregando />
        ) : mensais.isError ? (
          <AlertaProblema erro={mensais.error} aoTentarNovamente={() => void mensais.refetch()} />
        ) : mensais.data.length === 0 ? (
          <p className={estilos.nota}>
            Nenhuma comissão mensal. Ela é gerada quando o contrato está ativo, tem início e mensalidade, e o produto tem
            uma regra mensal vigente na data da venda.
          </p>
        ) : (
          <Tabela
            legenda="Comissões mensais do contrato"
            colunas={colunas}
            linhas={mensais.data}
            chaveLinha={(m) => m.comissaoId}
          />
        )}
      </Secao>
      {mesDetalhado && (
        <SecaoRecebimentos
          key={mesDetalhado.comissaoId}
          titulo={`Recebimentos de ${formatarData(mesDetalhado.dataPrevista)}`}
          comissao={{ id: mesDetalhado.comissaoId, status: mesDetalhado.status }}
        />
      )}
      {recebendo && <RecebimentoDoMes mes={recebendo} aoFechar={() => setRecebendo(null)} />}
      {cancelando && (
        <PainelCancelamento
          aoFechar={() => setCancelando(null)}
          titulo="Cancelar comissão do mês"
          descricao={`Cancela só a comissão prevista para ${formatarData(cancelando.dataPrevista)}. É definitivo: este mês não é gerado de novo.`}
          textoBotao="Cancelar comissão"
          textoSucesso="Comissão do mês cancelada"
          executar={(dados) => cancelar.mutateAsync({ comissaoId: cancelando.comissaoId, dados })}
        />
      )}
    </>
  )
}

/** O painel sugere o saldo ao abrir, então só é montado com a situação da parcela em mãos. */
function RecebimentoDoMes({ mes, aoFechar }: { mes: ComissaoMensal; aoFechar: () => void }) {
  const parcela = { id: mes.parcelaId, numero: 1, valor: mes.valor, dataPrevistaPagamento: mes.dataPrevista }
  const { situacoes, erro, carregando } = useSituacoesParcelas([parcela])
  if (erro) return <AlertaProblema erro={erro} titulo="Não foi possível carregar o saldo da comissão" />
  if (carregando) return null
  return <PainelRecebimento parcela={parcela} situacao={situacoes[parcela.id]} totalParcelas={1} aoFechar={aoFechar} />
}
