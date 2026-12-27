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
import { formatarDocumento } from '../../lib/documento'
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
  { chave: 'documento', titulo: 'Documento', render: (c) => <span className="num">{c.documento ? formatarDocumento(c.documento) : TRACO}</span> },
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
  const buscaUrl = parametros.get('busca') ?? ''
  const [busca, setBusca] = useState(buscaUrl)
  const buscaAtrasada = useAtrasado(busca.trim())
  const [novoAberto, setNovoAberto] = useState(false)

  // leva a busca digitada para a URL (voltando à primeira página)
  useEffect(() => {
    if (buscaAtrasada === buscaUrl) return
    setParametros(
      (atuais) => {
        const novos = new URLSearchParams(atuais)
        if (buscaAtrasada) novos.set('busca', buscaAtrasada)
        else novos.delete('busca')
        novos.delete('pagina')
        return novos
      },
      { replace: true },
    )
  }, [buscaAtrasada, buscaUrl, setParametros])

  const consulta = useClientes({ busca: buscaUrl || undefined, pagina, tamanho: 20 })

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
        contexto="Quem compra de você. Abra um cliente para ver tudo o que ele já contratou."
        acoes={
          <Botao variante="primario" onClick={() => setNovoAberto(true)}>
            Novo cliente
          </Botao>
        }
      />

      <BarraFiltros rotulo="Buscar clientes">
        <CampoTexto
          rotulo="Buscar por nome ou CPF/CNPJ"
          type="search"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          placeholder="Digite parte do nome ou do número"
        />
      </BarraFiltros>

      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <AlertaProblema erro={consulta.error} aoTentarNovamente={() => void consulta.refetch()} />
      ) : consulta.data.conteudo.length === 0 ? (
        buscaUrl ? (
          <EstadoVazio titulo={`Nenhum cliente com “${buscaUrl}”.`}>
            <p>Confira o nome ou o CPF/CNPJ, ou limpe a busca para ver todos.</p>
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
