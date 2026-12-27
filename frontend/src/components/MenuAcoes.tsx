import { useEffect, useId, useRef, useState } from 'react'
import { Botao } from './Botao'
import estilos from './MenuAcoes.module.css'

export interface ItemMenu {
  texto: string
  aoClicar: () => void
  perigo?: boolean
}

/** Ações raras ou definitivas, fora do caminho da ação principal. Sem itens, não aparece. */
export function MenuAcoes({ itens }: { itens: ItemMenu[] }) {
  const [aberto, setAberto] = useState(false)
  const raiz = useRef<HTMLDivElement>(null)
  const id = useId()

  useEffect(() => {
    if (!aberto) return
    const fora = (e: PointerEvent) => {
      if (!raiz.current?.contains(e.target as Node)) setAberto(false)
    }
    document.addEventListener('pointerdown', fora)
    return () => document.removeEventListener('pointerdown', fora)
  }, [aberto])

  if (itens.length === 0) return null
  return (
    <div
      ref={raiz}
      className={estilos.menu}
      onBlur={(e) => {
        if (e.relatedTarget && !e.currentTarget.contains(e.relatedTarget)) setAberto(false)
      }}
      onKeyDown={(e) => {
        if (e.key !== 'Escape' || !aberto) return
        setAberto(false)
        raiz.current?.querySelector('button')?.focus()
      }}
    >
      <Botao aria-expanded={aberto} aria-controls={aberto ? id : undefined} onClick={() => setAberto(!aberto)}>
        Mais ações <span aria-hidden="true">▾</span>
      </Botao>
      {aberto && (
        <ul id={id} className={estilos.lista}>
          {itens.map((item) => (
            <li key={item.texto}>
              <button
                type="button"
                className={estilos.item}
                data-perigo={item.perigo || undefined}
                onClick={() => {
                  setAberto(false)
                  item.aoClicar()
                }}
              >
                {item.texto}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
