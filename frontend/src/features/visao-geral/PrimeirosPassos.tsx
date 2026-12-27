import { useQueries } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { catalogoApi } from '../../api/catalogo'
import { chaves } from '../../api/queryKeys'
import { Botao, BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { useClientes } from '../clientes/hooks'
import { useTodosProdutos } from '../produtos/hooks'
import estilos from './VisaoGeral.module.css'

/** Roteiro de quem ainda não registrou nenhuma venda: do produto à primeira venda. */
export function PrimeirosPassos({ aoRegistrarVenda }: { aoRegistrarVenda: () => void }) {
  const produtos = useTodosProdutos()
  const clientes = useClientes({ tamanho: 1 })
  const regras = useQueries({
    queries: (produtos.data ?? []).map((p) => ({
      queryKey: chaves.catalogo.regras(p.id),
      queryFn: ({ signal }: { signal: AbortSignal }) => catalogoApi.regras(p.id, signal),
    })),
  })
  const erro = produtos.error ?? clientes.error ?? regras.find((r) => r.isError)?.error
  if (erro) {
    return (
      <Secao titulo="Primeiros passos">
        <AlertaProblema erro={erro} />
      </Secao>
    )
  }
  if (!produtos.data || !clientes.data || regras.some((r) => r.isPending)) return <Carregando />

  const temProduto = produtos.data.length > 0
  const passos: { titulo: string; texto: string; feito: boolean; acao: ReactNode }[] = [
    {
      titulo: 'Cadastre o que você vende',
      texto: 'Crie uma categoria e, dentro dela, o produto.',
      feito: temProduto,
      acao: (
        <BotaoLink to="/produtos" variante="primario">
          Cadastrar produto
        </BotaoLink>
      ),
    },
    {
      titulo: 'Diga quanto você ganha',
      texto: 'Abra o produto e cadastre a regra de comissão: um valor fixo ou uma porcentagem.',
      feito: regras.some((r) => (r.data?.length ?? 0) > 0),
      acao: (
        <BotaoLink
          to={temProduto ? `/produtos/${produtos.data[0].id}` : '/produtos'}
          variante="primario"
        >
          Definir comissão
        </BotaoLink>
      ),
    },
    {
      titulo: 'Cadastre um cliente',
      texto: 'Basta o nome. O resto pode ficar para depois.',
      feito: clientes.data.totalElementos > 0,
      acao: (
        <BotaoLink to="/clientes" variante="primario">
          Cadastrar cliente
        </BotaoLink>
      ),
    },
    {
      titulo: 'Registre a primeira venda',
      texto: 'Escolha o cliente e o produto. Ao fechar a venda, o sistema calcula sua comissão.',
      feito: false,
      acao: (
        <Botao variante="primario" onClick={aoRegistrarVenda}>
          Registrar venda
        </Botao>
      ),
    },
  ]
  const atual = passos.findIndex((p) => !p.feito)

  return (
    <Secao titulo="Primeiros passos" resumo={`${passos.filter((p) => p.feito).length} de ${passos.length} prontos`}>
      <ol className={estilos.passos}>
        {passos.map((passo, i) => (
          <li key={passo.titulo} data-feito={passo.feito || undefined} aria-current={i === atual ? 'step' : undefined}>
            <span className={estilos.passoNumero} aria-hidden="true">
              {passo.feito ? '✓' : i + 1}
            </span>
            <div>
              <p className={estilos.atencaoTitulo}>
                {passo.titulo}
                {passo.feito && <span className="visualmente-oculto"> (pronto)</span>}
              </p>
              <p className={estilos.nota}>{passo.texto}</p>
            </div>
            {i === atual && passo.acao}
          </li>
        ))}
      </ol>
    </Secao>
  )
}
