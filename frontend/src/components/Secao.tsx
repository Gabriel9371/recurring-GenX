import { useId, type ReactNode } from 'react'
import estilos from './Secao.module.css'

interface Props {
  titulo: string
  /** Complemento curto ao lado do título (ex.: status ou total). */
  resumo?: ReactNode
  acoes?: ReactNode
  children: ReactNode
}

/** Bloco do livro-razão: título, régua fina e conteúdo, sem caixa em volta. */
export function Secao({ titulo, resumo, acoes, children }: Props) {
  const id = useId()
  return (
    <section className={estilos.secao} aria-labelledby={id}>
      <div className={estilos.topo}>
        <div className={estilos.tituloLinha}>
          <h2 id={id} className={estilos.titulo}>
            {titulo}
          </h2>
          {resumo && <div className={estilos.resumo}>{resumo}</div>}
        </div>
        {acoes && <div className={estilos.acoes}>{acoes}</div>}
      </div>
      {children}
    </section>
  )
}

interface ItemDados {
  termo: string
  valor: ReactNode
  /** Ocupa a linha inteira (textos longos). */
  largo?: boolean
  numerico?: boolean
}

export function ListaDados({ itens }: { itens: ItemDados[] }) {
  return (
    <dl className={estilos.dados}>
      {itens.map((item) => (
        <div key={item.termo} className={item.largo ? estilos.largo : undefined}>
          <dt>{item.termo}</dt>
          <dd className={item.numerico ? 'num' : undefined}>{item.valor}</dd>
        </div>
      ))}
    </dl>
  )
}
