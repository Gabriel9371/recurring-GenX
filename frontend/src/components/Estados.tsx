import type { ReactNode } from 'react'
import { ApiError, mensagemDeErro } from '../api/client'
import { Botao } from './Botao'
import estilos from './Estados.module.css'

export function Carregando({ texto = 'Carregando…' }: { texto?: string }) {
  return (
    <div className={estilos.carregando} role="status" aria-live="polite">
      <span className={estilos.linha} />
      <span className={estilos.linha} />
      <span className={estilos.linha} />
      <span className="visualmente-oculto">{texto}</span>
    </div>
  )
}

interface PropsVazio {
  titulo: string
  children?: ReactNode
  acao?: ReactNode
}

export function EstadoVazio({ titulo, children, acao }: PropsVazio) {
  return (
    <div className={estilos.vazio}>
      <p className={estilos.vazioTitulo}>{titulo}</p>
      {children && <div className={estilos.vazioTexto}>{children}</div>}
      {acao && <div>{acao}</div>}
    </div>
  )
}

interface PropsProblema {
  erro: unknown
  titulo?: string
  aoTentarNovamente?: () => void
  /** Campos já exibidos junto aos inputs; não se repetem aqui. */
  camposExibidos?: string[]
}

/** Erro da API: detalhe do Problem Details e erros de campo não mapeados. */
export function AlertaProblema({ erro, titulo, aoTentarNovamente, camposExibidos = [] }: PropsProblema) {
  const errosCampo =
    erro instanceof ApiError ? erro.erros.filter((e) => !camposExibidos.includes(e.campo)) : []
  const tituloPadrao =
    erro instanceof ApiError && erro.status === 409 ? 'Operação recusada' : 'Não foi possível concluir'
  return (
    <div className={estilos.problema} role="alert">
      <p className={estilos.problemaTitulo}>{titulo ?? tituloPadrao}</p>
      <p>{mensagemDeErro(erro)}</p>
      {errosCampo.length > 0 && (
        <ul className={estilos.problemaLista}>
          {errosCampo.map((e) => (
            <li key={`${e.campo}-${e.mensagem}`}>
              <strong>{e.campo}</strong>: {e.mensagem}
            </li>
          ))}
        </ul>
      )}
      {aoTentarNovamente && (
        <div>
          <Botao compacto onClick={aoTentarNovamente}>
            Tentar novamente
          </Botao>
        </div>
      )}
    </div>
  )
}
