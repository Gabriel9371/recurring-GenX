import { useEffect, useId, useRef, type FormEventHandler, type ReactNode } from 'react'
import estilos from './Painel.module.css'

interface Props {
  aberto: boolean
  aoFechar: () => void
  titulo: string
  descricao?: ReactNode
  children: ReactNode
  /** Botões do rodapé. */
  rodape?: ReactNode
  /** Quando informado, o conteúdo vira um <form> e o rodapé fica dentro dele. */
  aoEnviar?: FormEventHandler<HTMLFormElement>
  /** "lateral" (formulários) ou "central" (confirmações curtas). */
  forma?: 'lateral' | 'central'
}

/**
 * Painel modal baseado em <dialog>: foco preso, Esc fecha e o fundo fica inerte.
 * Usado para as ações (criar, editar, fechar venda, registrar recebimento).
 */
export function Painel({ aberto, aoFechar, titulo, descricao, children, rodape, aoEnviar, forma = 'lateral' }: Props) {
  const ref = useRef<HTMLDialogElement>(null)
  const idTitulo = useId()

  useEffect(() => {
    const dialogo = ref.current
    if (!dialogo) return
    if (aberto && !dialogo.open) {
      if (typeof dialogo.showModal === 'function') dialogo.showModal()
      else dialogo.setAttribute('open', '')
      // começa no primeiro campo, e não no botão de fechar
      dialogo.querySelector<HTMLElement>('form :is(input, select, textarea):not(:disabled)')?.focus()
    } else if (!aberto && dialogo.open) {
      if (typeof dialogo.close === 'function') dialogo.close()
      else dialogo.removeAttribute('open')
    }
  }, [aberto])

  const corpo = (
    <>
      <div className={estilos.corpo}>{children}</div>
      {rodape && <div className={estilos.rodape}>{rodape}</div>}
    </>
  )

  return (
    <dialog
      ref={ref}
      className={estilos.painel}
      data-forma={forma}
      aria-labelledby={idTitulo}
      onCancel={(evento) => {
        evento.preventDefault()
        aoFechar()
      }}
      onClick={(evento) => {
        // clique no fundo fecha, menos em formulários: descartaria o que foi digitado
        if (!aoEnviar && evento.target === ref.current) aoFechar()
      }}
    >
      {aberto && (
        <div className={estilos.conteudo}>
          <header className={estilos.cabecalho}>
            <div>
              <h2 id={idTitulo} className={estilos.titulo}>
                {titulo}
              </h2>
              {descricao && <div className={estilos.descricao}>{descricao}</div>}
            </div>
            <button type="button" className={estilos.fechar} onClick={aoFechar} aria-label="Fechar painel">
              <svg viewBox="0 0 16 16" width="16" height="16" aria-hidden="true">
                <path d="M4 4l8 8M12 4l-8 8" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
              </svg>
            </button>
          </header>
          {aoEnviar ? (
            <form className={estilos.formulario} onSubmit={aoEnviar} noValidate>
              {corpo}
            </form>
          ) : (
            corpo
          )}
        </div>
      )}
    </dialog>
  )
}
