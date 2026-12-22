import type { ReactNode } from 'react'
import estilos from './BarraFiltros.module.css'

/** Filtros da listagem, alinhados pela base; quebram em telas estreitas. */
export function BarraFiltros({ children, rotulo }: { children: ReactNode; rotulo: string }) {
  return (
    <search className={estilos.barra} aria-label={rotulo}>
      {children}
    </search>
  )
}
