import { createContext, useContext } from 'react'

export interface ContextoAvisos {
  avisar: (texto: string) => void
}

export const ContextoAvisosReact = createContext<ContextoAvisos | null>(null)

export function useAvisos(): ContextoAvisos {
  const contexto = useContext(ContextoAvisosReact)
  if (!contexto) throw new Error('useAvisos precisa estar dentro de AvisosProvider')
  return contexto
}
