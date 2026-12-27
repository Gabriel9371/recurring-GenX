import type { ParcelaComissao } from '../../api/types'
import { AlertaProblema } from '../../components/Estados'
import { useSituacoesParcelas } from './hooks'
import { PainelRecebimento } from './PaineisAcao'

interface Props {
  parcela: ParcelaComissao
  totalParcelas: number
  aoFechar: () => void
}

/** O painel sugere o saldo ao abrir, então só é montado com a situação da parcela em mãos. */
export function RecebimentoDaParcela({ parcela, totalParcelas, aoFechar }: Props) {
  const { situacoes, erro, carregando } = useSituacoesParcelas([parcela])
  if (erro) return <AlertaProblema erro={erro} titulo="Não foi possível carregar o saldo da comissão" />
  if (carregando) return null
  return (
    <PainelRecebimento
      parcela={parcela}
      situacao={situacoes[parcela.id]}
      totalParcelas={totalParcelas}
      aoFechar={aoFechar}
    />
  )
}
