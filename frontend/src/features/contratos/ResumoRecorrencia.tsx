import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { formatarMoeda, pluralizar } from '../../lib/format'
import { Numeros } from '../comissoes/Numeros'
import { useRecorrencia } from './hooks'

/** Quanto entra por mês com os contratos ativos de hoje. */
export function ResumoRecorrencia() {
  const recorrencia = useRecorrencia()

  return (
    <Secao titulo="Receita recorrente">
      {recorrencia.isPending ? (
        <Carregando />
      ) : recorrencia.isError ? (
        <AlertaProblema erro={recorrencia.error} aoTentarNovamente={() => void recorrencia.refetch()} />
      ) : (
        <Numeros
          itens={[
            {
              termo: 'Sua comissão por mês',
              valor: formatarMoeda(recorrencia.data.comissaoMensal),
              detalhe: 'pelas regras mensais',
            },
            {
              termo: 'Mensalidades dos clientes',
              valor: formatarMoeda(recorrencia.data.mensalidades),
              detalhe: pluralizar(recorrencia.data.contratosAtivos, 'contrato ativo', 'contratos ativos'),
            },
          ]}
        />
      )}
    </Secao>
  )
}
