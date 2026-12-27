import type { CSSProperties } from 'react'
import type { ParcelaComissao, SituacaoParcela } from '../../api/types'
import { descreverPrevisao, formatarData, formatarMoeda } from '../../lib/format'
import { SITUACAO_PARCELA } from '../../lib/labels'
import { proporcoesVisuais } from './proporcoes'
import estilos from './ReguaParcelas.module.css'

interface Props {
  parcelas: ParcelaComissao[]
  /** Situação de cada parcela, pelo id; ausente enquanto carrega. */
  situacoes: Record<number, SituacaoParcela | undefined>
  /** Comissão cancelada: a régua fica esmaecida e sem interação. */
  cancelada?: boolean
  /** Clique numa parcela (ex.: registrar recebimento). */
  aoSelecionar?: (parcela: ParcelaComissao) => void
  /** Decide se a parcela aceita clique (ex.: saldo restante > 0 segundo a API). */
  selecionavel?: (parcela: ParcelaComissao, situacao: SituacaoParcela | undefined) => boolean
}

function descreverParcela(parcela: ParcelaComissao, situacao: SituacaoParcela | undefined, total: number) {
  const base = `Parcela ${parcela.numero} de ${total}, ${formatarMoeda(parcela.valor)}, ${descreverPrevisao(parcela.dataPrevistaPagamento)}`
  if (!situacao) return `${base}, situação carregando`
  const partes = [base, SITUACAO_PARCELA[situacao.situacao].texto, `recebido ${formatarMoeda(situacao.valorRecebidoLiquido)}`]
  if (situacao.totalEstornado > 0) partes.push(`estornado ${formatarMoeda(situacao.totalEstornado)}`)
  partes.push(`falta receber ${formatarMoeda(situacao.saldoRestante)}`)
  return partes.join(', ')
}

/**
 * Régua de parcelas: uma célula por parcela da comissão, com largura
 * proporcional ao valor da parcela. O preenchimento mostra o recebido
 * líquido (menta) e o estornado (rosa hachurado) informados pela API.
 */
export function ReguaParcelas({ parcelas, situacoes, cancelada = false, aoSelecionar, selecionavel }: Props) {
  const ordenadas = [...parcelas].sort((a, b) => a.numero - b.numero)
  const total = ordenadas.length
  const temEstorno = ordenadas.some((p) => (situacoes[p.id]?.totalEstornado ?? 0) > 0)

  return (
    <div className={estilos.regua} data-cancelada={cancelada || undefined}>
      <ol className={estilos.trilho} aria-label="Régua de parcelas da comissão">
        {ordenadas.map((parcela) => {
          const situacao = situacoes[parcela.id]
          const { liquido, estornado } = proporcoesVisuais(situacao)
          const clicavel =
            !cancelada && aoSelecionar !== undefined && (selecionavel ? selecionavel(parcela, situacao) : true)
          const estilo = {
            '--peso': Math.max(parcela.valor, 0.01),
            '--liquido': liquido,
            '--estornado': estornado,
          } as CSSProperties
          const descricao = descreverParcela(parcela, situacao, total)
          const celula = (
            <>
              <span className={estilos.celula} data-situacao={situacao?.situacao ?? 'CARREGANDO'}>
                <span className={estilos.liquido} />
                <span className={estilos.estornado} />
              </span>
              <span className={estilos.rotulos}>
                <span className={estilos.numero}>
                  {parcela.numero}/{total}
                </span>
                <span className={`${estilos.valor} num`}>{formatarMoeda(parcela.valor)}</span>
                <span className={`${estilos.data} num`}>
                  {parcela.dataPrevistaPagamento ? formatarData(parcela.dataPrevistaPagamento) : 'Sem previsão'}
                </span>
              </span>
            </>
          )
          return (
            <li key={parcela.id} className={estilos.item} style={estilo}>
              {clicavel ? (
                <button
                  type="button"
                  className={estilos.alvo}
                  aria-label={`${descricao}. Registrar recebimento`}
                  onClick={() => aoSelecionar?.(parcela)}
                >
                  {celula}
                </button>
              ) : (
                <div className={estilos.alvo} role="img" aria-label={descricao}>
                  {celula}
                </div>
              )}
            </li>
          )
        })}
      </ol>
      <ul className={estilos.legenda} aria-label="Legenda da régua">
        <li>
          <span className={estilos.amostra} data-tipo="liquido" aria-hidden="true" />
          Recebido
        </li>
        {temEstorno && (
          <li>
            <span className={estilos.amostra} data-tipo="estornado" aria-hidden="true" />
            Estornado
          </li>
        )}
        <li>
          <span className={estilos.amostra} data-tipo="aberto" aria-hidden="true" />
          A receber
        </li>
      </ul>
    </div>
  )
}
