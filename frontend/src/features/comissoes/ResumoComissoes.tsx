import { Link } from 'react-router'
import { BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { formatarData, formatarMoeda, pluralizar } from '../../lib/format'
import { useResumoFinanceiro } from './hooks'
import { Numeros } from './Numeros'

/** Quanto falta receber, o que atrasou e o que entrou no mês. */
export function ResumoComissoes() {
  const resumo = useResumoFinanceiro()

  return (
    <Secao
      titulo="Comissões"
      acoes={
        <BotaoLink to="/comissoes" variante="fantasma" compacto>
          Ver comissões
        </BotaoLink>
      }
    >
      {resumo.isPending ? (
        <Carregando />
      ) : resumo.isError ? (
        <AlertaProblema erro={resumo.error} aoTentarNovamente={() => void resumo.refetch()} />
      ) : (
        <Numeros
          itens={[
            {
              termo: 'Próximo recebimento',
              valor: formatarMoeda(resumo.data.valorProximaData),
              detalhe: resumo.data.proximaData
                ? `previsto para ${formatarData(resumo.data.proximaData)}`
                : 'nada previsto',
            },
            {
              termo: 'Atrasado',
              valor: formatarMoeda(resumo.data.valorAtrasado),
              alerta: resumo.data.parcelasAtrasadas > 0,
              detalhe:
                resumo.data.parcelasAtrasadas > 0 ? (
                  <Link to="/comissoes?situacao=ATRASADA">
                    {pluralizar(resumo.data.parcelasAtrasadas, 'parcela', 'parcelas')}
                  </Link>
                ) : (
                  'nenhuma parcela'
                ),
            },
            {
              termo: 'Total a receber',
              valor: formatarMoeda(resumo.data.totalAReceber),
              detalhe: 'inclui o atrasado',
            },
            { termo: 'Recebido neste mês', valor: formatarMoeda(resumo.data.recebidoNoMes) },
          ]}
        />
      )}
    </Secao>
  )
}
