import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import type { StatusVenda } from '../../api/types'
import { BarraFiltros } from '../../components/BarraFiltros'
import { Botao } from '../../components/Botao'
import { CampoSelecao, CampoTexto } from '../../components/Campos'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Paginacao } from '../../components/Paginacao'
import { LISTA_STATUS_VENDA, STATUS_VENDA } from '../../lib/labels'
import { lerInteiro } from '../../lib/useAtrasado'
import { FiltroCliente } from '../clientes/FiltroCliente'
import { FiltroProduto } from '../produtos/FiltroProduto'
import { useVendas } from './hooks'
import { PainelVenda } from './PainelVenda'
import { TabelaVendas } from './TabelaVendas'

const DATA_VALIDA = /^\d{4}-\d{2}-\d{2}$/

export function VendasPage() {
  const navigate = useNavigate()
  const [parametros, setParametros] = useSearchParams()
  const [novaAberta, setNovaAberta] = useState(false)

  const pagina = lerInteiro(parametros.get('pagina'))
  const statusUrl = parametros.get('status')
  const status = LISTA_STATUS_VENDA.includes(statusUrl as StatusVenda) ? (statusUrl as StatusVenda) : undefined
  const clienteId = lerInteiro(parametros.get('clienteId')) || undefined
  const produtoId = lerInteiro(parametros.get('produtoId')) || undefined
  const de = parametros.get('de') ?? ''
  const ate = parametros.get('ate') ?? ''
  const intervaloInvalido = DATA_VALIDA.test(de) && DATA_VALIDA.test(ate) && ate < de

  const consulta = useVendas(
    {
      status,
      clienteId,
      produtoId,
      dataVendaDe: DATA_VALIDA.test(de) ? de : undefined,
      dataVendaAte: DATA_VALIDA.test(ate) ? ate : undefined,
      pagina,
      tamanho: 20,
    },
    !intervaloInvalido,
  )

  function atualizar(chave: string, valor: string) {
    setParametros((atuais) => {
      const novos = new URLSearchParams(atuais)
      if (valor) novos.set(chave, valor)
      else novos.delete(chave)
      if (chave !== 'pagina') novos.delete('pagina')
      return novos
    })
  }

  const filtrando = !!(status || clienteId || produtoId || de || ate)

  return (
    <>
      <PageHeader
        titulo="Vendas"
        contexto="Cada produto oferecido a um cliente, da negociação ao fechamento."
        acoes={
          <Botao variante="primario" onClick={() => setNovaAberta(true)}>
            Nova venda
          </Botao>
        }
      />

      <BarraFiltros rotulo="Filtrar vendas">
        <CampoSelecao rotulo="Status" value={status ?? ''} onChange={(e) => atualizar('status', e.target.value)}>
          <option value="">Todos os status</option>
          {LISTA_STATUS_VENDA.map((s) => (
            <option key={s} value={s}>
              {STATUS_VENDA[s].texto}
            </option>
          ))}
        </CampoSelecao>
        <FiltroCliente clienteId={clienteId} aoMudar={(id) => atualizar('clienteId', id)} />
        <FiltroProduto produtoId={produtoId} aoMudar={(id) => atualizar('produtoId', id)} />
        <CampoTexto rotulo="Vendidas a partir de" type="date" value={de} onChange={(e) => atualizar('de', e.target.value)} />
        <CampoTexto
          rotulo="Vendidas até"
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
      ) : consulta.data.conteudo.length === 0 ? (
        filtrando ? (
          <EstadoVazio
            titulo="Nenhuma venda com esses filtros."
            acao={<Botao onClick={() => setParametros({})}>Limpar filtros</Botao>}
          />
        ) : (
          <EstadoVazio
            titulo="Nenhuma venda registrada."
            acao={
              <Botao variante="primario" onClick={() => setNovaAberta(true)}>
                Registrar a primeira venda
              </Botao>
            }
          >
            <p>Uma venda começa em negociação. Quando você a fecha, o sistema calcula sua comissão e as datas de recebimento.</p>
          </EstadoVazio>
        )
      ) : (
        <>
          <TabelaVendas vendas={consulta.data.conteudo} ocupado={consulta.isPlaceholderData} />
          <Paginacao
            pagina={consulta.data}
            aoMudar={(p) => atualizar('pagina', p > 0 ? String(p) : '')}
            singular="venda"
            plural="vendas"
          />
        </>
      )}

      {novaAberta && (
        <PainelVenda aoFechar={() => setNovaAberta(false)} aoSalvar={(venda) => navigate(`/vendas/${venda.id}`)} />
      )}
    </>
  )
}
