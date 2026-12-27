import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { BarraFiltros } from '../../components/BarraFiltros'
import { Botao } from '../../components/Botao'
import { CampoTexto } from '../../components/Campos'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Paginacao } from '../../components/Paginacao'
import { lerInteiro, useAtrasado } from '../../lib/useAtrasado'
import { FiltroCliente } from '../clientes/FiltroCliente'
import { useNegociacoes } from './hooks'
import { PainelNegociacao } from './PainelNegociacao'
import { TabelaNegociacoes } from './TabelaNegociacoes'

export function NegociacoesPage() {
  const navigate = useNavigate()
  const [parametros, setParametros] = useSearchParams()
  const pagina = lerInteiro(parametros.get('pagina'))
  const clienteId = lerInteiro(parametros.get('clienteId')) || undefined
  const tituloUrl = parametros.get('titulo') ?? ''
  const [busca, setBusca] = useState(tituloUrl)
  const buscaAtrasada = useAtrasado(busca.trim())
  const [novaAberta, setNovaAberta] = useState(false)

  // leva a busca digitada para a URL (voltando à primeira página)
  useEffect(() => {
    if (buscaAtrasada === tituloUrl) return
    setParametros(
      (atuais) => {
        const novos = new URLSearchParams(atuais)
        if (buscaAtrasada) novos.set('titulo', buscaAtrasada)
        else novos.delete('titulo')
        novos.delete('pagina')
        return novos
      },
      { replace: true },
    )
  }, [buscaAtrasada, tituloUrl, setParametros])

  const consulta = useNegociacoes({ clienteId, titulo: tituloUrl || undefined, pagina, tamanho: 20 })

  function atualizar(chave: 'clienteId' | 'pagina', valor: string) {
    setParametros((atuais) => {
      const novos = new URLSearchParams(atuais)
      if (valor) novos.set(chave, valor)
      else novos.delete(chave)
      if (chave !== 'pagina') novos.delete('pagina')
      return novos
    })
  }

  function limparFiltros() {
    setBusca('')
    atualizar('clienteId', '')
  }

  const filtrando = !!(tituloUrl || clienteId)

  return (
    <>
      <PageHeader
        titulo="Negociações"
        contexto="Propostas em andamento. Uma negociação pode juntar várias vendas do mesmo cliente."
        acoes={
          <Botao variante="primario" onClick={() => setNovaAberta(true)}>
            Nova negociação
          </Botao>
        }
      />

      <BarraFiltros rotulo="Filtrar negociações">
        <CampoTexto
          rotulo="Buscar por título"
          type="search"
          maxLength={200}
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          placeholder="Digite parte do título"
        />
        <FiltroCliente clienteId={clienteId} aoMudar={(id) => atualizar('clienteId', id)} />
      </BarraFiltros>

      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <AlertaProblema erro={consulta.error} aoTentarNovamente={() => void consulta.refetch()} />
      ) : consulta.data.conteudo.length === 0 ? (
        filtrando ? (
          <EstadoVazio
            titulo="Nenhuma negociação com esses filtros."
            acao={<Botao onClick={limparFiltros}>Limpar filtros</Botao>}
          />
        ) : (
          <EstadoVazio
            titulo="Nenhuma negociação cadastrada."
            acao={
              <Botao variante="primario" onClick={() => setNovaAberta(true)}>
                Criar a primeira negociação
              </Botao>
            }
          >
            <p>Uma negociação reúne as vendas de uma mesma ocasião para um cliente.</p>
          </EstadoVazio>
        )
      ) : (
        <>
          <TabelaNegociacoes negociacoes={consulta.data.conteudo} ocupado={consulta.isPlaceholderData} />
          <Paginacao
            pagina={consulta.data}
            aoMudar={(p) => atualizar('pagina', p > 0 ? String(p) : '')}
            singular="negociação"
            plural="negociações"
          />
        </>
      )}

      {novaAberta && (
        <PainelNegociacao
          aoFechar={() => setNovaAberta(false)}
          aoSalvar={(negociacao) => navigate(`/negociacoes/${negociacao.id}`)}
        />
      )}
    </>
  )
}
