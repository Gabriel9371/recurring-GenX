import { useSearchParams } from 'react-router'
import type { StatusContrato } from '../../api/types'
import { BarraFiltros } from '../../components/BarraFiltros'
import { Botao, BotaoLink } from '../../components/Botao'
import { CampoSelecao, CampoTexto } from '../../components/Campos'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Paginacao } from '../../components/Paginacao'
import { LISTA_STATUS_CONTRATO, STATUS_CONTRATO } from '../../lib/labels'
import { lerInteiro } from '../../lib/useAtrasado'
import { FiltroCliente } from '../clientes/FiltroCliente'
import { useContratos } from './hooks'
import { TabelaContratos } from './TabelaContratos'

export function ContratosPage() {
  const [parametros, setParametros] = useSearchParams()
  const pagina = lerInteiro(parametros.get('pagina'))
  const clienteId = lerInteiro(parametros.get('clienteId')) || undefined
  const statusUrl = parametros.get('status') as StatusContrato
  const status = LISTA_STATUS_CONTRATO.includes(statusUrl) ? statusUrl : undefined
  const terminaAte = parametros.get('terminaAte') ?? ''
  const dataFimAte = /^\d{4}-\d{2}-\d{2}$/.test(terminaAte) ? terminaAte : undefined
  const consulta = useContratos({ clienteId, status, dataFimAte, pagina, tamanho: 20 })

  function atualizar(chave: 'clienteId' | 'status' | 'terminaAte' | 'pagina', valor: string) {
    setParametros((atuais) => {
      const novos = new URLSearchParams(atuais)
      if (valor) novos.set(chave, valor)
      else novos.delete(chave)
      if (chave !== 'pagina') novos.delete('pagina')
      return novos
    })
  }

  return (
    <>
      <PageHeader
        titulo="Contratos"
        contexto="Clientes que pagam mensalidade. Enquanto o contrato está ativo, sua comissão mensal continua."
      />

      <BarraFiltros rotulo="Filtrar contratos">
        <FiltroCliente clienteId={clienteId} aoMudar={(id) => atualizar('clienteId', id)} />
        <CampoSelecao rotulo="Status" value={status ?? ''} onChange={(e) => atualizar('status', e.target.value)}>
          <option value="">Todos os status</option>
          {LISTA_STATUS_CONTRATO.map((s) => (
            <option key={s} value={s}>
              {STATUS_CONTRATO[s].texto}
            </option>
          ))}
        </CampoSelecao>
        <CampoTexto
          rotulo="Terminam até"
          type="date"
          value={terminaAte}
          onChange={(e) => atualizar('terminaAte', e.target.value)}
        />
      </BarraFiltros>

      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <AlertaProblema erro={consulta.error} aoTentarNovamente={() => void consulta.refetch()} />
      ) : consulta.data.conteudo.length === 0 ? (
        clienteId || status || terminaAte ? (
          <EstadoVazio
            titulo="Nenhum contrato com esses filtros."
            acao={<Botao onClick={() => setParametros({})}>Limpar filtros</Botao>}
          />
        ) : (
          <EstadoVazio
            titulo="Nenhum contrato cadastrado."
            acao={<BotaoLink to="/vendas?status=FECHADA">Ver vendas fechadas</BotaoLink>}
          >
            <p>Abra uma venda fechada de produto com mensalidade para criar o contrato dela.</p>
          </EstadoVazio>
        )
      ) : (
        <>
          <TabelaContratos contratos={consulta.data.conteudo} ocupado={consulta.isPlaceholderData} />
          <Paginacao
            pagina={consulta.data}
            aoMudar={(p) => atualizar('pagina', p > 0 ? String(p) : '')}
            singular="contrato"
            plural="contratos"
          />
        </>
      )}
    </>
  )
}
