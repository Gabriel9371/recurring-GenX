import type { Pagina } from '../api/types'
import { pluralizar } from '../lib/format'
import { Botao } from './Botao'
import estilos from './Paginacao.module.css'

interface Props {
  pagina: Pick<Pagina<unknown>, 'pagina' | 'totalPaginas' | 'totalElementos'>
  aoMudar: (pagina: number) => void
  singular: string
  plural: string
}

export function Paginacao({ pagina, aoMudar, singular, plural }: Props) {
  const total = Math.max(pagina.totalPaginas, 1)
  return (
    <nav className={estilos.paginacao} aria-label="Paginação">
      <p className={estilos.resumo}>
        {pluralizar(pagina.totalElementos, singular, plural)}
        {total > 1 && `, página ${pagina.pagina + 1} de ${total}`}
      </p>
      {total > 1 && (
        <div className={estilos.botoes}>
          <Botao compacto disabled={pagina.pagina <= 0} onClick={() => aoMudar(pagina.pagina - 1)}>
            Anterior
          </Botao>
          <Botao compacto disabled={pagina.pagina + 1 >= total} onClick={() => aoMudar(pagina.pagina + 1)}>
            Próxima
          </Botao>
        </div>
      )}
    </nav>
  )
}
