/**
 * Lê um percentual digitado ("12,5", "12.5", "10%"), com até quatro casas.
 * Devolve null para texto vazio e NaN para texto inválido.
 */
export function lerPercentual(texto: string): number | null {
  const limpo = texto.replace(/[\s%]/g, '').replace(',', '.')
  if (limpo === '') return null
  return /^\d{1,3}(\.\d{1,4})?$/.test(limpo) ? Number(limpo) : Number.NaN
}

export function percentualParaCampo(valor: number | null | undefined): string {
  return valor === null || valor === undefined ? '' : String(valor).replace('.', ',')
}
