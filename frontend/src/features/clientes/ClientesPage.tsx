import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import type { Cliente } from '../../api/types'
import { BarraFiltros } from '../../components/BarraFiltros'
import { Botao } from '../../components/Botao'
import { CampoTexto } from '../../components/Campos'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Paginacao } from '../../components/Paginacao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { TRACO } from '../../lib/format'
import { STATUS_CLIENTE, TIPO_PESSOA } from '../../lib/labels'
import { lerInteiro, useAtrasado } from '../../lib/useAtrasado'
import { useClientes } from './hooks'
import { PainelCliente } from './PainelCliente'

const COLUNAS: Coluna<Cliente>[] = [
  {
    chave: 'nome',
    titulo: 'Nome',
    principal: true,
    render: (c) => <Link to={`/clientes/${c.id}`}>{c.nome}</Link>,
  },
  { chave: 'tipo', titulo: 'Tipo', render: (c) => TIPO_PESSOA[c.tipoPessoa] },
  { chave: 'documento', titulo: 'Documento', render: (c) => <span className="num">{c.documento ?? TRACO}</span> },
  { chave: 'contato', titulo: 'Contato', render: (c) => c.email ?? c.telefone ?? TRACO },
  {
    chave: 'status',
    titulo: 'Situação',
    render: (c) => <StatusBadge rotulo={c.ativo ? STATUS_CLIENTE.ativo : STATUS_CLIENTE.inativo} />,
  },
]

export function ClientesPage() {
  const navigate = useNavigate()
  const [parametros, setParametros] = useSearchParams()
  const pagina = lerInteiro(parametros.get('pagina'))
  const nomeUrl = parametros.get('nome') ?? ''
  const [busca, setBusca] = useState(nomeUrl)
  const buscaAtrasada = useAtrasado(busca.trim())
  const [novoAberto, setNovoAberto] = useState(false)

  // leva a busca digitada para a URL (voltando à primeira página)
  useEffect(() => {
    if (buscaAtrasada === nomeUrl) return
    setParametros(
      (atuais) => {
        const novos = new URLSearchParams(atuais)
        if (buscaAtrasada) novos.set('nome', buscaAtrasada)
        else novos.delete('nome')
        novos.delete('pagina')
        return novos
      },
      { replace: true },
    )
  }, [buscaAtrasada, nomeUrl, setParametros])

  const consulta = useClientes({ nome: nomeUrl || undefined, pagina, tamanho: 20 })

  function irParaPagina(nova: number) {
    setParametros((atuais) => {
      const novos = new URLSearchParams(atuais)
      if (nova > 0) novos.set('pagina', String(nova))
      else novos.delete('pagina')
      return novos
    })
  }

  return (
    <>
      <PageHeader
        titulo="Clientes"
        acoes={
          <Botao variante="primario" onClick={() => setNovoAberto(true)}>
            Novo cliente
          </Botao>
        }
      />

      <BarraFiltros rotulo="Buscar clientes">
        <CampoTexto
          rotulo="Buscar por nome"
          type="search"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          placeholder="Digite parte do nome"
        />
      </BarraFiltros>

      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <AlertaProblema erro={consulta.error} aoTentarNovamente={() => void consulta.refetch()} />
      ) : consulta.data.conteudo.length === 0 ? (
        nomeUrl ? (
          <EstadoVazio titulo={`Nenhum cliente com “${nomeUrl}” no nome.`}>
            <p>Confira a grafia ou limpe a busca para ver todos.</p>
          </EstadoVazio>
        ) : (
          <EstadoVazio
            titulo="Nenhum cliente cadastrado."
            acao={
              <Botao variante="primario" onClick={() => setNovoAberto(true)}>
                Cadastrar o primeiro cliente
              </Botao>
            }
          >
            <p>Clientes são o ponto de partida de negociações, vendas e contratos.</p>
          </EstadoVazio>
        )
      ) : (
        <>
          <Tabela
            legenda="Clientes"
            colunas={COLUNAS}
            linhas={consulta.data.conteudo}
            chaveLinha={(c) => c.id}
            ocupado={consulta.isPlaceholderData}
          />
          <Paginacao pagina={consulta.data} aoMudar={irParaPagina} singular="cliente" plural="clientes" />
        </>
      )}

      {novoAberto && (
        <PainelCliente
          aoFechar={() => setNovoAberto(false)}
          aoSalvar={(cliente) => navigate(`/clientes/${cliente.id}`)}
        />
      )}
    </>
  )
}
