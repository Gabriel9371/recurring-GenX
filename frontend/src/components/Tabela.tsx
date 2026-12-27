import type { ReactNode } from 'react'
import estilos from './Tabela.module.css'

export interface Coluna<T> {
  chave: string
  titulo: string
  render: (linha: T) => ReactNode
  alinhar?: 'inicio' | 'fim'
  /** Coluna principal: em telas estreitas vira o título da linha empilhada. */
  principal?: boolean
}

interface Props<T> {
  colunas: Coluna<T>[]
  linhas: T[]
  chaveLinha: (linha: T) => string | number
  legenda: string
  ocupado?: boolean
}

/**
 * Tabela do livro-razão. Abaixo de 720px cada linha vira um bloco empilhado
 * com rótulos (data-rotulo), sem perder a leitura das colunas.
 */
export function Tabela<T>({ colunas, linhas, chaveLinha, legenda, ocupado }: Props<T>) {
  return (
    <div className={estilos.rolagem}>
      <table className={estilos.tabela} aria-busy={ocupado || undefined}>
        <caption className="visualmente-oculto">{legenda}</caption>
        <thead>
          <tr>
            {colunas.map((c) => (
              <th key={c.chave} scope="col" data-alinhar={c.alinhar}>
                {c.titulo}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {linhas.map((linha) => (
            <tr key={chaveLinha(linha)}>
              {colunas.map((c) => (
                <td
                  key={c.chave}
                  data-alinhar={c.alinhar}
                  data-rotulo={c.titulo}
                  data-principal={c.principal || undefined}
                  className={c.alinhar === 'fim' ? 'num' : undefined}
                >
                  {c.render(linha)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
