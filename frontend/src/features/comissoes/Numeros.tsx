import type { ReactNode } from 'react'
import estilos from './comissoes.module.css'

export interface Numero {
  termo: string
  valor: string
  detalhe?: ReactNode
  alerta?: boolean
}

/** Valores em destaque, lado a lado. */
export function Numeros({ itens }: { itens: Numero[] }) {
  return (
    <dl className={estilos.numeros}>
      {itens.map((n) => (
        <div key={n.termo} data-alerta={n.alerta || undefined}>
          <dt>{n.termo}</dt>
          <dd className={estilos.valor}>{n.valor}</dd>
          {n.detalhe && <dd className={estilos.detalhe}>{n.detalhe}</dd>}
        </div>
      ))}
    </dl>
  )
}
