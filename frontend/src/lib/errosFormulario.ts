import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '../api/client'

/**
 * Leva os erros de campo do Problem Details (`erros[]`) para o formulário.
 * Devolve os campos aplicados, para que o alerta geral não os repita.
 */
export function aplicarErrosDoServidor<T extends FieldValues>(
  erro: unknown,
  setError: UseFormSetError<T>,
  camposDoFormulario: readonly Path<T>[],
): string[] {
  if (!(erro instanceof ApiError)) return []
  const aplicados: string[] = []
  for (const { campo, mensagem } of erro.erros) {
    if ((camposDoFormulario as readonly string[]).includes(campo)) {
      setError(campo as Path<T>, { type: 'servidor', message: mensagem })
      aplicados.push(campo)
    }
  }
  return aplicados
}
