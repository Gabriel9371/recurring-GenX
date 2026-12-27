import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import type { Categoria, Produto } from '../../api/types'
import { Botao } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarMoeda, pluralizar } from '../../lib/format'
import { MODELO_COBRANCA, STATUS_CLIENTE } from '../../lib/labels'
import { useCategorias, useTodosProdutos } from './hooks'
import { PainelCategoria } from './PainelCategoria'
import { PainelProduto } from './PainelProduto'
import { PainelSituacao } from './PainelSituacao'
import estilos from './produtos.module.css'

const COLUNAS: Coluna<Produto>[] = [
  {
    chave: 'nome',
    titulo: 'Produto',
    principal: true,
    render: (p) => (
      <span>
        <Link to={`/produtos/${p.id}`}>{p.nome}</Link>
        {p.produtoPaiNome && <span className={estilos.pai}> em {p.produtoPaiNome}</span>}
      </span>
    ),
  },
  { chave: 'modelo', titulo: 'Cobrança', render: (p) => MODELO_COBRANCA[p.modeloCobranca] },
  { chave: 'unico', titulo: 'Preço único', alinhar: 'fim', render: (p) => formatarMoeda(p.precoPadraoUnico) },
  { chave: 'adesao', titulo: 'Adesão', alinhar: 'fim', render: (p) => formatarMoeda(p.precoPadraoAdesao) },
  { chave: 'mensal', titulo: 'Mensalidade', alinhar: 'fim', render: (p) => formatarMoeda(p.precoPadraoMensalidade) },
  {
    chave: 'ativo',
    titulo: 'Situação',
    render: (p) => <StatusBadge rotulo={p.ativo ? STATUS_CLIENTE.ativo : STATUS_CLIENTE.inativo} />,
  },
]

type PainelAberto =
  | { tipo: 'nova-categoria' }
  | { tipo: 'novo-produto'; categoriaId?: number }
  | { tipo: 'editar-categoria' | 'situacao-categoria'; categoria: Categoria }

export function ProdutosPage() {
  const navigate = useNavigate()
  const produtos = useTodosProdutos()
  const categorias = useCategorias()
  const [painel, setPainel] = useState<PainelAberto | null>(null)
  const fechar = () => setPainel(null)

  const erro = produtos.error ?? categorias.error
  const temCategoriaAtiva = categorias.data?.some((c) => c.ativo) ?? false

  return (
    <>
      <PageHeader
        titulo="Produtos e categorias"
        contexto="O que você vende. Abra um produto para definir quanto você ganha com ele."
        acoes={
          <>
            <Botao onClick={() => setPainel({ tipo: 'nova-categoria' })}>Nova categoria</Botao>
            {temCategoriaAtiva && (
              <Botao variante="primario" onClick={() => setPainel({ tipo: 'novo-produto' })}>
                Novo produto
              </Botao>
            )}
          </>
        }
      />
      {erro ? (
        <AlertaProblema
          erro={erro}
          aoTentarNovamente={() => {
            void produtos.refetch()
            void categorias.refetch()
          }}
        />
      ) : !produtos.data || !categorias.data ? (
        <Carregando />
      ) : categorias.data.length === 0 ? (
        <EstadoVazio titulo="O catálogo está vazio.">
          <p>Comece por uma categoria. Depois cadastre os produtos e a regra de comissão de cada um.</p>
        </EstadoVazio>
      ) : (
        categorias.data.map((categoria) => {
          const daCategoria = produtos.data.filter((p) => p.categoriaId === categoria.id)
          return (
            <Secao
              key={categoria.id}
              titulo={categoria.nome}
              resumo={
                <>
                  {pluralizar(daCategoria.length, 'produto', 'produtos')}
                  {!categoria.ativo && ', categoria inativa'}
                </>
              }
              acoes={
                <>
                  <Botao
                    compacto
                    variante="fantasma"
                    aria-label={`Editar categoria ${categoria.nome}`}
                    onClick={() => setPainel({ tipo: 'editar-categoria', categoria })}
                  >
                    Editar
                  </Botao>
                  <Botao
                    compacto
                    variante="fantasma"
                    aria-label={`${categoria.ativo ? 'Inativar' : 'Reativar'} categoria ${categoria.nome}`}
                    onClick={() => setPainel({ tipo: 'situacao-categoria', categoria })}
                  >
                    {categoria.ativo ? 'Inativar' : 'Reativar'}
                  </Botao>
                  {categoria.ativo && (
                    <Botao
                      compacto
                      aria-label={`Novo produto em ${categoria.nome}`}
                      onClick={() => setPainel({ tipo: 'novo-produto', categoriaId: categoria.id })}
                    >
                      Novo produto
                    </Botao>
                  )}
                </>
              }
            >
              {categoria.descricao && <p className={estilos.nota}>{categoria.descricao}</p>}
              {daCategoria.length ? (
                <Tabela
                  legenda={`Produtos de ${categoria.nome}`}
                  colunas={COLUNAS}
                  linhas={daCategoria}
                  chaveLinha={(p) => p.id}
                />
              ) : (
                <p className={estilos.nota}>Nenhum produto nesta categoria.</p>
              )}
            </Secao>
          )
        })
      )}

      {painel?.tipo === 'nova-categoria' && <PainelCategoria aoFechar={fechar} />}
      {painel?.tipo === 'editar-categoria' && <PainelCategoria categoria={painel.categoria} aoFechar={fechar} />}
      {painel?.tipo === 'situacao-categoria' && (
        <PainelSituacao tipo="categoria" item={painel.categoria} aoFechar={fechar} />
      )}
      {painel?.tipo === 'novo-produto' && (
        <PainelProduto
          categoriaId={painel.categoriaId}
          aoFechar={fechar}
          aoSalvar={(produto) => navigate(`/produtos/${produto.id}`)}
        />
      )}
    </>
  )
}
