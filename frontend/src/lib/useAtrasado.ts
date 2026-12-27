import { useEffect, useState } from 'react'

/** Valor que só muda depois de `atrasoMs` sem alterações (busca enquanto digita). */
export function useAtrasado<T>(valor: T, atrasoMs = 300): T {
  const [atrasado, setAtrasado] = useState(valor)
  useEffect(() => {
    const id = window.setTimeout(() => setAtrasado(valor), atrasoMs)
    return () => window.clearTimeout(id)
  }, [valor, atrasoMs])
  return atrasado
}

/** Lê um inteiro não negativo de um parâmetro da URL. */
export function lerInteiro(valor: string | null, padrao = 0): number {
  const numero = Number(valor)
  return Number.isInteger(numero) && numero >= 0 ? numero : padrao
}
