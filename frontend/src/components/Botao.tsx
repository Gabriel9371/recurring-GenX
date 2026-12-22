import type { ButtonHTMLAttributes, ReactNode } from 'react'
import { Link, type LinkProps } from 'react-router'
import estilos from './Botao.module.css'

export type VarianteBotao = 'primario' | 'secundario' | 'fantasma' | 'perigo'

interface Comum {
  variante?: VarianteBotao
  compacto?: boolean
  children: ReactNode
}

function classes(variante: VarianteBotao, compacto: boolean, extra?: string) {
  return [estilos.botao, estilos[variante], compacto ? estilos.compacto : '', extra ?? ''].filter(Boolean).join(' ')
}

type PropsBotao = Comum & ButtonHTMLAttributes<HTMLButtonElement> & { ocupado?: boolean }

export function Botao({
  variante = 'secundario',
  compacto = false,
  ocupado = false,
  className,
  children,
  disabled,
  type = 'button',
  ...resto
}: PropsBotao) {
  return (
    <button
      type={type}
      className={classes(variante, compacto, className)}
      disabled={disabled || ocupado}
      aria-busy={ocupado || undefined}
      {...resto}
    >
      {children}
    </button>
  )
}

type PropsLink = Comum & LinkProps

export function BotaoLink({ variante = 'secundario', compacto = false, className, children, ...resto }: PropsLink) {
  return (
    <Link className={classes(variante, compacto, className)} {...resto}>
      {children}
    </Link>
  )
}
