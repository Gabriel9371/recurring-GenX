/*
 * CPF e CNPJ. A API guarda só letras e dígitos; o CNPJ pode ter letras nas
 * 12 primeiras posições (formato alfanumérico, em vigor desde julho de 2026).
 */
import type { TipoPessoa } from '../api/types'

const semMascara = (texto: string) => texto.replace(/[^0-9a-z]/gi, '').toUpperCase()

/** Com a pontuação de CPF ou CNPJ; o que não tem o tamanho de nenhum dos dois volta como veio. */
export function formatarDocumento(documento: string): string {
  const d = semMascara(documento)
  if (/^\d{11}$/.test(d)) return d.replace(/(...)(...)(...)(..)/, '$1.$2.$3-$4')
  if (/^[0-9A-Z]{12}\d{2}$/.test(d)) return d.replace(/(..)(...)(...)(....)(..)/, '$1.$2.$3/$4-$5')
  return documento
}

/** Dígito verificador por módulo 11. Letras valem o código ASCII menos 48, como definiu a Receita. */
function digito(base: string, pesoMaximo: number): string {
  let soma = 0
  for (let i = 0; i < base.length; i++) {
    const peso = 2 + ((base.length - 1 - i) % (pesoMaximo - 1))
    soma += (base.charCodeAt(i) - 48) * peso
  }
  const resto = soma % 11
  return String(resto < 2 ? 0 : 11 - resto)
}

/** Confere tamanho e dígitos verificadores. */
export function documentoValido(documento: string, tipo: TipoPessoa): boolean {
  const d = semMascara(documento)
  const [formato, tamanhoBase, pesoMaximo] =
    tipo === 'FISICA' ? ([/^\d{11}$/, 9, 11] as const) : ([/^[0-9A-Z]{12}\d{2}$/, 12, 9] as const)
  // sequências como 111.111.111-11 passam na conta, mas não existem
  if (!formato.test(d) || /^(.)\1+$/.test(d)) return false
  const base = d.slice(0, tamanhoBase)
  const primeiro = digito(base, pesoMaximo)
  return d.slice(tamanhoBase) === primeiro + digito(base + primeiro, pesoMaximo)
}
