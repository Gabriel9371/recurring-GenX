import type { ReactNode } from 'react'
import { Link } from 'react-router'
import estilos from './PageHeader.module.css'

interface Props {
  titulo: ReactNode
  /** Linha de contexto abaixo do título (status, cliente, datas). */
  contexto?: ReactNode
  acoes?: ReactNode
  voltar?: { para: string; texto: string }
}

export function PageHeader({ titulo, contexto, acoes, voltar }: Props) {
  return (
    <header className={estilos.cabecalho}>
      <div className={estilos.texto}>
        {voltar && (
          <Link to={voltar.para} className={estilos.voltar}>
            <span aria-hidden="true">‹</span> {voltar.texto}
          </Link>
        )}
        <h1 className={estilos.titulo}>{titulo}</h1>
        {contexto && <div className={estilos.contexto}>{contexto}</div>}
      </div>
      {acoes && <div className={estilos.acoes}>{acoes}</div>}
    </header>
  )
}
