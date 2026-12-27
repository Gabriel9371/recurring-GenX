import { useQuery } from '@tanstack/react-query'
import { catalogoApi } from '../../api/catalogo'
import { chaves } from '../../api/queryKeys'
import type { Categoria, Produto } from '../../api/types'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarMoeda, pluralizar, TRACO } from '../../lib/format'
import { MODELO_COBRANCA, STATUS_CLIENTE } from '../../lib/labels'
import { useProdutos } from '../vendas/hooks'

const COLUNAS: Coluna<Produto>[] = [
  {
    chave: 'nome',
    titulo: 'Produto',
    principal: true,
    render: (p) => (
      <span>
        {p.nome}
        {p.produtoPaiNome && <span style={{ color: 'var(--lua)' }}> em {p.produtoPaiNome}</span>}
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

/** Catálogo somente leitura: a API ainda não expõe cadastro de produtos. */
export function ProdutosPage() {
  const produtos = useProdutos()
  const categorias = useQuery({
    queryKey: chaves.catalogo.categorias,
    queryFn: ({ signal }) => catalogoApi.categorias(signal),
  })

  const carregando = produtos.isPending || categorias.isPending
  const erro = produtos.error ?? categorias.error

  return (
    <>
      <PageHeader
        titulo="Produtos e categorias"
        contexto="Consulta do catálogo. O cadastro de produtos e regras de comissão ainda não está disponível na API."
      />
      {carregando ? (
        <Carregando />
      ) : erro ? (
        <AlertaProblema
          erro={erro}
          aoTentarNovamente={() => {
            void produtos.refetch()
            void categorias.refetch()
          }}
        />
      ) : categorias.data!.length === 0 && produtos.data!.length === 0 ? (
        <EstadoVazio titulo="O catálogo está vazio.">
          <p>Categorias, produtos e regras de comissão são carregados diretamente no banco por enquanto.</p>
        </EstadoVazio>
      ) : (
        categorias.data!.map((categoria: Categoria) => {
          const daCategoria = produtos.data!.filter((p) => p.categoriaId === categoria.id)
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
            >
              {categoria.descricao && <p style={{ color: 'var(--lua)', maxWidth: '72ch' }}>{categoria.descricao}</p>}
              {daCategoria.length ? (
                <Tabela legenda={`Produtos de ${categoria.nome}`} colunas={COLUNAS} linhas={daCategoria} chaveLinha={(p) => p.id} />
              ) : (
                <p style={{ color: 'var(--lua)' }}>{TRACO}</p>
              )}
            </Secao>
          )
        })
      )}
    </>
  )
}
