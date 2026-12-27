import { useCallback, useMemo, useState, type ReactNode } from 'react'
import estilos from './Avisos.module.css'
import { ContextoAvisosReact } from './avisosContexto'

interface Aviso {
  id: number
  texto: string
}

const DURACAO_MS = 4500

/** Confirmações rápidas ("Venda fechada"), anunciadas para leitores de tela. */
export function AvisosProvider({ children }: { children: ReactNode }) {
  const [avisos, setAvisos] = useState<Aviso[]>([])

  const avisar = useCallback((texto: string) => {
    const id = Date.now() + Math.random()
    setAvisos((atuais) => [...atuais.slice(-2), { id, texto }])
    window.setTimeout(() => setAvisos((atuais) => atuais.filter((a) => a.id !== id)), DURACAO_MS)
  }, [])

  const valor = useMemo(() => ({ avisar }), [avisar])

  return (
    <ContextoAvisosReact.Provider value={valor}>
      {children}
      <div className={estilos.pilha} role="status" aria-live="polite">
        {avisos.map((aviso) => (
          <p key={aviso.id} className={estilos.aviso}>
            <span className={estilos.marca} aria-hidden="true" />
            {aviso.texto}
          </p>
        ))}
      </div>
    </ContextoAvisosReact.Provider>
  )
}
