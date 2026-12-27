import { useState } from 'react'
import { Link, useParams } from 'react-router'
import type { Produto, RegraComissao } from '../../api/types'
import { Botao } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { MenuAcoes } from '../../components/MenuAcoes'
import { PageHeader } from '../../components/PageHeader'
import { ListaDados, Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarMoeda, hojeISO } from '../../lib/format'
import { MODELO_COBRANCA, STATUS_CLIENTE } from '../../lib/labels'
import { descreverCalculo, situacaoRegra } from './apresentacao'
import { useProduto, useRegras } from './hooks'
import { PainelProduto } from './PainelProduto'
import { PainelRegra } from './PainelRegra'
import { PainelSituacao } from './PainelSituacao'
import estilos from './produtos.module.css'

const VOLTAR = { para: '/produtos', texto: 'Produtos e categorias' }

export function ProdutoDetalhePage() {
  const id = Number(useParams().id)
  const produto = useProduto(id)

  if (!Number.isInteger(id) || id <= 0) {
    return (
      <>
        <PageHeader titulo="Produto não encontrado" voltar={VOLTAR} />
        <EstadoVazio titulo="O endereço não indica um produto válido." />
      </>
    )
  }
  if (produto.isPending || produto.isError) {
    return (
      <>
        <PageHeader titulo="Produto" voltar={VOLTAR} />
        {produto.isPending ? (
          <Carregando />
        ) : (
          <AlertaProblema erro={produto.error} aoTentarNovamente={() => void produto.refetch()} />
        )}
      </>
    )
  }
  return <DetalheProduto produto={produto.data} />
}

type PainelAberto =
  | { tipo: 'editar' | 'situacao' | 'nova-regra' }
  | { tipo: 'editar-regra' | 'situacao-regra'; regra: RegraComissao }

function DetalheProduto({ produto }: { produto: Produto }) {
  const [painel, setPainel] = useState<PainelAberto | null>(null)
  const fechar = () => setPainel(null)
  const precos = [
    { termo: 'Preço padrão', valor: produto.precoPadraoUnico },
    { termo: 'Adesão padrão', valor: produto.precoPadraoAdesao },
    { termo: 'Mensalidade padrão', valor: produto.precoPadraoMensalidade },
  ].filter((p) => p.valor !== null)

  return (
    <>
      <PageHeader
        voltar={VOLTAR}
        titulo={produto.nome}
        contexto={
          <>
            <StatusBadge rotulo={produto.ativo ? STATUS_CLIENTE.ativo : STATUS_CLIENTE.inativo} />
            <span>{produto.categoriaNome}</span>
            <span>{MODELO_COBRANCA[produto.modeloCobranca]}</span>
          </>
        }
        acoes={
          <>
            <Botao onClick={() => setPainel({ tipo: 'editar' })}>Editar</Botao>
            {produto.ativo ? (
              <MenuAcoes
                itens={[{ texto: 'Inativar produto', perigo: true, aoClicar: () => setPainel({ tipo: 'situacao' }) }]}
              />
            ) : (
              <Botao variante="primario" onClick={() => setPainel({ tipo: 'situacao' })}>
                Reativar produto
              </Botao>
            )}
          </>
        }
      />

      <Secao titulo="Dados do produto">
        <ListaDados
          itens={[
            ...(precos.length
              ? precos.map((p) => ({ termo: p.termo, valor: formatarMoeda(p.valor), numerico: true }))
              : [{ termo: 'Preço padrão', valor: 'Não definido' }]),
            ...(produto.produtoPaiId
              ? [
                  {
                    termo: 'Faz parte de',
                    valor: <Link to={`/produtos/${produto.produtoPaiId}`}>{produto.produtoPaiNome}</Link>,
                  },
                ]
              : []),
            ...(produto.descricao ? [{ termo: 'Descrição', valor: produto.descricao, largo: true }] : []),
          ]}
        />
      </Secao>

      <RegrasDoProduto produto={produto} aoAbrir={setPainel} />

      {painel?.tipo === 'editar' && <PainelProduto produto={produto} aoFechar={fechar} />}
      {painel?.tipo === 'situacao' && <PainelSituacao tipo="produto" item={produto} aoFechar={fechar} />}
      {painel?.tipo === 'nova-regra' && <PainelRegra produto={produto} aoFechar={fechar} />}
      {painel?.tipo === 'editar-regra' && <PainelRegra produto={produto} regra={painel.regra} aoFechar={fechar} />}
      {painel?.tipo === 'situacao-regra' && <PainelSituacao tipo="regra" item={painel.regra} aoFechar={fechar} />}
    </>
  )
}

function RegrasDoProduto({ produto, aoAbrir }: { produto: Produto; aoAbrir: (painel: PainelAberto) => void }) {
  const regras = useRegras(produto.id)
  const hoje = hojeISO()
  const semVigente = regras.data && !regras.data.some((r) => situacaoRegra(r, hoje).texto === 'Em vigor')

  const colunas: Coluna<RegraComissao>[] = [
    { chave: 'nome', titulo: 'Regra', principal: true, render: (r) => r.nome },
    { chave: 'calculo', titulo: 'Comissão', render: descreverCalculo },
    {
      chave: 'vigencia',
      titulo: 'Vale',
      render: (r) =>
        r.vigenciaFim
          ? `${formatarData(r.vigenciaInicio)} a ${formatarData(r.vigenciaFim)}`
          : `Desde ${formatarData(r.vigenciaInicio)}`,
    },
    { chave: 'situacao', titulo: 'Situação', render: (r) => <StatusBadge rotulo={situacaoRegra(r, hoje)} /> },
    {
      chave: 'acoes',
      titulo: 'Ações',
      render: (r) => (
        <span className={estilos.acoes}>
          <Botao
            compacto
            variante="fantasma"
            aria-label={`Editar regra ${r.nome}`}
            onClick={() => aoAbrir({ tipo: 'editar-regra', regra: r })}
          >
            Editar
          </Botao>
          <Botao
            compacto
            variante="fantasma"
            aria-label={`${r.ativo ? 'Inativar' : 'Reativar'} regra ${r.nome}`}
            onClick={() => aoAbrir({ tipo: 'situacao-regra', regra: r })}
          >
            {r.ativo ? 'Inativar' : 'Reativar'}
          </Botao>
        </span>
      ),
    },
  ]

  return (
    <Secao
      titulo="Quanto você ganha com este produto"
      acoes={
        <Botao compacto variante={semVigente ? 'primario' : 'secundario'} onClick={() => aoAbrir({ tipo: 'nova-regra' })}>
          Nova regra
        </Botao>
      }
    >
      {regras.isPending ? (
        <Carregando />
      ) : regras.isError ? (
        <AlertaProblema erro={regras.error} aoTentarNovamente={() => void regras.refetch()} />
      ) : (
        <>
          {semVigente && (
            <p className={estilos.nota}>
              Nenhuma regra vale hoje. Cadastre quanto você ganha com este produto para poder fechar as vendas dele.
            </p>
          )}
          {regras.data.length > 0 && (
            <Tabela
              legenda={`Regras de comissão de ${produto.nome}`}
              colunas={colunas}
              linhas={regras.data}
              chaveLinha={(r) => r.id}
            />
          )}
        </>
      )}
    </Secao>
  )
}
