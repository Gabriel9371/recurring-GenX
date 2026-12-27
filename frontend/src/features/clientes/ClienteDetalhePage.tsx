import { useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import type { Cliente } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao, BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { MenuAcoes } from '../../components/MenuAcoes'
import { PageHeader } from '../../components/PageHeader'
import { Painel } from '../../components/Painel'
import { Paginacao } from '../../components/Paginacao'
import { ListaDados, Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { formatarDocumento } from '../../lib/documento'
import { formatarDataHora, TRACO } from '../../lib/format'
import { STATUS_CLIENTE, TIPO_PESSOA } from '../../lib/labels'
import { TabelaContratos } from '../contratos/TabelaContratos'
import { useContratos } from '../contratos/hooks'
import { PainelNegociacao } from '../negociacoes/PainelNegociacao'
import { TabelaNegociacoes } from '../negociacoes/TabelaNegociacoes'
import { useNegociacoes } from '../negociacoes/hooks'
import { PainelVenda } from '../vendas/PainelVenda'
import { TabelaVendas } from '../vendas/TabelaVendas'
import { useVendas } from '../vendas/hooks'
import { useAlternarAtivoCliente, useCliente } from './hooks'
import { PainelCliente } from './PainelCliente'

type PainelAberto = 'editar' | 'inativar' | 'negociacao' | 'venda' | null

export function ClienteDetalhePage() {
  const id = Number(useParams().id)
  const cliente = useCliente(id)

  if (!Number.isInteger(id) || id <= 0) {
    return (
      <>
        <PageHeader titulo="Cliente não encontrado" voltar={{ para: '/clientes', texto: 'Clientes' }} />
        <EstadoVazio titulo="O endereço não indica um cliente válido." />
      </>
    )
  }
  if (cliente.isPending) {
    return (
      <>
        <PageHeader titulo="Cliente" voltar={{ para: '/clientes', texto: 'Clientes' }} />
        <Carregando />
      </>
    )
  }
  if (cliente.isError) {
    return (
      <>
        <PageHeader titulo="Cliente" voltar={{ para: '/clientes', texto: 'Clientes' }} />
        <AlertaProblema erro={cliente.error} aoTentarNovamente={() => void cliente.refetch()} />
      </>
    )
  }
  return <DetalheCliente cliente={cliente.data} />
}

function DetalheCliente({ cliente }: { cliente: Cliente }) {
  const navigate = useNavigate()
  const { avisar } = useAvisos()
  const [painel, setPainel] = useState<PainelAberto>(null)
  const [paginaNegociacoes, setPaginaNegociacoes] = useState(0)
  const [paginaContratos, setPaginaContratos] = useState(0)
  const [paginaVendas, setPaginaVendas] = useState(0)
  const alternar = useAlternarAtivoCliente()
  const negociacoes = useNegociacoes({ clienteId: cliente.id, pagina: paginaNegociacoes, tamanho: 10 })
  const contratos = useContratos({ clienteId: cliente.id, pagina: paginaContratos, tamanho: 10 })
  const vendas = useVendas({ clienteId: cliente.id, pagina: paginaVendas, tamanho: 10 })

  function ativar() {
    alternar.mutate(cliente, { onSuccess: () => avisar('Cliente reativado') })
  }

  return (
    <>
      <PageHeader
        voltar={{ para: '/clientes', texto: 'Clientes' }}
        titulo={cliente.nome}
        contexto={
          <>
            <StatusBadge rotulo={cliente.ativo ? STATUS_CLIENTE.ativo : STATUS_CLIENTE.inativo} />
            <span>{TIPO_PESSOA[cliente.tipoPessoa]}</span>
            {cliente.documento && <span className="num">{formatarDocumento(cliente.documento)}</span>}
          </>
        }
        acoes={
          <>
            <Botao onClick={() => setPainel('editar')}>Editar</Botao>
            {cliente.ativo ? (
              <>
                <MenuAcoes
                  itens={[
                    { texto: 'Nova negociação', aoClicar: () => setPainel('negociacao') },
                    { texto: 'Inativar cliente', perigo: true, aoClicar: () => setPainel('inativar') },
                  ]}
                />
                <Botao variante="primario" onClick={() => setPainel('venda')}>
                  Nova venda
                </Botao>
              </>
            ) : (
              <Botao variante="primario" ocupado={alternar.isPending} onClick={ativar}>
                Reativar cliente
              </Botao>
            )}
          </>
        }
      />

      {alternar.isError && painel === null && <AlertaProblema erro={alternar.error} />}

      <Secao titulo="Dados do cliente">
        <ListaDados
          itens={[
            { termo: 'E-mail', valor: cliente.email ? <a href={`mailto:${cliente.email}`}>{cliente.email}</a> : TRACO },
            { termo: 'Telefone', valor: cliente.telefone ?? TRACO, numerico: true },
            { termo: 'Cadastrado em', valor: formatarDataHora(cliente.criadoEm), numerico: true },
            { termo: 'Última alteração', valor: formatarDataHora(cliente.atualizadoEm), numerico: true },
            ...(cliente.inativadoEm
              ? [{ termo: 'Inativado em', valor: formatarDataHora(cliente.inativadoEm), numerico: true }]
              : []),
            { termo: 'Observação', valor: cliente.observacao ?? 'Sem observação.', largo: true },
          ]}
        />
      </Secao>

      <Secao
        titulo="Negociações"
        acoes={
          <Botao compacto onClick={() => setPainel('negociacao')}>
            Nova negociação
          </Botao>
        }
      >
        {negociacoes.isPending ? (
          <Carregando />
        ) : negociacoes.isError ? (
          <AlertaProblema erro={negociacoes.error} aoTentarNovamente={() => void negociacoes.refetch()} />
        ) : negociacoes.data.conteudo.length === 0 ? (
          <EstadoVazio titulo="Nenhuma negociação para este cliente." />
        ) : (
          <>
            <TabelaNegociacoes
              negociacoes={negociacoes.data.conteudo}
              semCliente
              ocupado={negociacoes.isPlaceholderData}
            />
            <Paginacao
              pagina={negociacoes.data}
              aoMudar={setPaginaNegociacoes}
              singular="negociação"
              plural="negociações"
            />
          </>
        )}
      </Secao>

      <Secao titulo="Vendas">
        {vendas.isPending ? (
          <Carregando />
        ) : vendas.isError ? (
          <AlertaProblema erro={vendas.error} aoTentarNovamente={() => void vendas.refetch()} />
        ) : vendas.data.conteudo.length === 0 ? (
          <EstadoVazio
            titulo="Nenhuma venda para este cliente."
            acao={
              cliente.ativo ? (
                <Botao variante="primario" onClick={() => setPainel('venda')}>
                  Registrar venda
                </Botao>
              ) : undefined
            }
          />
        ) : (
          <>
            <TabelaVendas vendas={vendas.data.conteudo} semCliente ocupado={vendas.isPlaceholderData} />
            <Paginacao pagina={vendas.data} aoMudar={setPaginaVendas} singular="venda" plural="vendas" />
          </>
        )}
      </Secao>

      <Secao
        titulo="Contratos"
        acoes={
          contratos.data && contratos.data.totalElementos > 0 ? (
            <BotaoLink to={`/contratos?clienteId=${cliente.id}`} variante="fantasma" compacto>
              Ver na lista de contratos
            </BotaoLink>
          ) : undefined
        }
      >
        {contratos.isPending ? (
          <Carregando />
        ) : contratos.isError ? (
          <AlertaProblema erro={contratos.error} aoTentarNovamente={() => void contratos.refetch()} />
        ) : contratos.data.conteudo.length === 0 ? (
          <EstadoVazio titulo="Nenhum contrato para este cliente.">
            <p>Contratos são criados a partir de uma venda fechada de produto com mensalidade.</p>
          </EstadoVazio>
        ) : (
          <>
            <TabelaContratos contratos={contratos.data.conteudo} semCliente ocupado={contratos.isPlaceholderData} />
            <Paginacao pagina={contratos.data} aoMudar={setPaginaContratos} singular="contrato" plural="contratos" />
          </>
        )}
      </Secao>

      {painel === 'editar' && <PainelCliente aoFechar={() => setPainel(null)} cliente={cliente} />}
      {painel === 'negociacao' && (
        <PainelNegociacao
          aoFechar={() => setPainel(null)}
          cliente={{ id: cliente.id, nome: cliente.nome }}
          aoSalvar={(negociacao) => navigate(`/negociacoes/${negociacao.id}`)}
        />
      )}
      {painel === 'venda' && (
        <PainelVenda
          aoFechar={() => setPainel(null)}
          cliente={{ id: cliente.id, nome: cliente.nome }}
          aoSalvar={(venda) => navigate(`/vendas/${venda.id}`)}
        />
      )}
      <Painel
        aberto={painel === 'inativar'}
        aoFechar={() => setPainel(null)}
        forma="central"
        titulo="Inativar cliente?"
        descricao="Clientes inativos não aparecem para novas vendas. O histórico é mantido e o cliente pode ser reativado."
        rodape={
          <>
            <Botao onClick={() => setPainel(null)}>Voltar</Botao>
            <Botao
              variante="perigo"
              ocupado={alternar.isPending}
              onClick={() =>
                alternar.mutate(cliente, {
                  onSuccess: () => {
                    avisar('Cliente inativado')
                    setPainel(null)
                  },
                })
              }
            >
              Inativar cliente
            </Botao>
          </>
        }
      >
        {alternar.isError ? <AlertaProblema erro={alternar.error} /> : <p>{cliente.nome}</p>}
      </Painel>
    </>
  )
}
