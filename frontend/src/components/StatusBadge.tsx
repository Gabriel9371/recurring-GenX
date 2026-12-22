import type { Rotulo } from '../lib/labels'
import estilos from './StatusBadge.module.css'

/** Status como ponto colorido + texto: a cor nunca é a única pista. */
export function StatusBadge({ rotulo }: { rotulo: Rotulo }) {
  return (
    <span className={estilos.status} data-tom={rotulo.tom}>
      <span className={estilos.ponto} aria-hidden="true" />
      {rotulo.texto}
    </span>
  )
}
