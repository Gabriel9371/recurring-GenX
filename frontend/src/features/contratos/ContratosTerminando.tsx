import { BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { hojeISO, pluralizar, somarDias } from '../../lib/format'
import estilos from './contratos.module.css'
import { useContratos } from './hooks'
import { TabelaContratos } from './TabelaContratos'

const DIAS = 30

/** Contratos ativos que pedem renovação: terminam em breve ou já passaram do fim. */
export function ContratosTerminando() {
  const limite = somarDias(hojeISO(), DIAS)
  const contratos = useContratos({ status: 'ATIVO', dataFimAte: limite, tamanho: 5 })

  return (
    <Secao
      titulo="Contratos para renovar"
      resumo={contratos.data && pluralizar(contratos.data.totalElementos, 'contrato', 'contratos')}
      acoes={
        contratos.data && contratos.data.totalElementos > contratos.data.conteudo.length ? (
          <BotaoLink to={`/contratos?status=ATIVO&terminaAte=${limite}`} variante="fantasma" compacto>
            Ver todos
          </BotaoLink>
        ) : null
      }
    >
      {contratos.isPending ? (
        <Carregando />
      ) : contratos.isError ? (
        <AlertaProblema erro={contratos.error} aoTentarNovamente={() => void contratos.refetch()} />
      ) : contratos.data.conteudo.length === 0 ? (
        <p className={estilos.nota}>Nenhum contrato ativo termina nos próximos {DIAS} dias.</p>
      ) : (
        <TabelaContratos contratos={contratos.data.conteudo} />
      )}
    </Secao>
  )
}
