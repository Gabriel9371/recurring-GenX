import { useId, type ComponentProps, type ReactNode } from 'react'
import estilos from './Campos.module.css'

interface Base {
  rotulo: string
  erro?: string
  dica?: ReactNode
  /** Marca o rótulo como opcional. */
  opcional?: boolean
}

function Moldura({
  id,
  rotulo,
  erro,
  dica,
  opcional,
  children,
}: Base & { id: string; children: ReactNode }) {
  return (
    <div className={estilos.campo} data-invalido={erro ? true : undefined}>
      <label htmlFor={id} className={estilos.rotulo}>
        {rotulo}
        {opcional && <span className={estilos.opcional}> (opcional)</span>}
      </label>
      {children}
      {dica && !erro && (
        <p id={`${id}-dica`} className={estilos.dica}>
          {dica}
        </p>
      )}
      {erro && (
        <p id={`${id}-erro`} className={estilos.erro}>
          {erro}
        </p>
      )}
    </div>
  )
}

function descricao(id: string, erro?: string, dica?: ReactNode) {
  if (erro) return `${id}-erro`
  if (dica) return `${id}-dica`
  return undefined
}

type PropsTexto = Base & ComponentProps<'input'> & { prefixo?: string }

export function CampoTexto({ rotulo, erro, dica, opcional, prefixo, className, id: idExterno, ...input }: PropsTexto) {
  const idGerado = useId()
  const id = idExterno ?? idGerado
  const campo = (
    <input
      id={id}
      className={[estilos.entrada, className].filter(Boolean).join(' ')}
      aria-invalid={erro ? true : undefined}
      aria-describedby={descricao(id, erro, dica)}
      {...input}
    />
  )
  return (
    <Moldura id={id} rotulo={rotulo} erro={erro} dica={dica} opcional={opcional}>
      {prefixo ? (
        <div className={estilos.comPrefixo}>
          <span className={estilos.prefixo} aria-hidden="true">
            {prefixo}
          </span>
          {campo}
        </div>
      ) : (
        campo
      )}
    </Moldura>
  )
}

/** Valor em reais digitado no padrão brasileiro (1.500,00). */
export function CampoMoeda(props: PropsTexto) {
  return <CampoTexto inputMode="decimal" autoComplete="off" prefixo="R$" placeholder="0,00" {...props} />
}

type PropsSelecao = Base & ComponentProps<'select'> & { children: ReactNode }

export function CampoSelecao({ rotulo, erro, dica, opcional, className, children, ...select }: PropsSelecao) {
  const id = useId()
  return (
    <Moldura id={id} rotulo={rotulo} erro={erro} dica={dica} opcional={opcional}>
      <select
        id={id}
        className={[estilos.entrada, estilos.selecao, className].filter(Boolean).join(' ')}
        aria-invalid={erro ? true : undefined}
        aria-describedby={descricao(id, erro, dica)}
        {...select}
      >
        {children}
      </select>
    </Moldura>
  )
}

type PropsArea = Base & ComponentProps<'textarea'>

export function CampoAreaTexto({ rotulo, erro, dica, opcional, className, rows = 3, ...area }: PropsArea) {
  const id = useId()
  return (
    <Moldura id={id} rotulo={rotulo} erro={erro} dica={dica} opcional={opcional}>
      <textarea
        id={id}
        rows={rows}
        className={[estilos.entrada, estilos.area, className].filter(Boolean).join(' ')}
        aria-invalid={erro ? true : undefined}
        aria-describedby={descricao(id, erro, dica)}
        {...area}
      />
    </Moldura>
  )
}

interface OpcaoEscolha {
  valor: string
  texto: string
}

type PropsEscolha = Omit<Base, 'dica' | 'opcional'> & {
  opcoes: OpcaoEscolha[]
} & Omit<ComponentProps<'input'>, 'type'>

/** Grupo de opções exclusivas (radio), apresentado como seletor segmentado. */
export function CampoEscolha({ rotulo, erro, opcoes, ...input }: PropsEscolha) {
  const id = useId()
  return (
    <fieldset className={estilos.escolha} aria-describedby={erro ? `${id}-erro` : undefined}>
      <legend className={estilos.rotulo}>{rotulo}</legend>
      <div className={estilos.segmentos}>
        {opcoes.map((opcao) => (
          <label key={opcao.valor} className={estilos.segmento}>
            <input type="radio" value={opcao.valor} {...input} />
            <span>{opcao.texto}</span>
          </label>
        ))}
      </div>
      {erro && (
        <p id={`${id}-erro`} className={estilos.erro}>
          {erro}
        </p>
      )}
    </fieldset>
  )
}

/** Linha de campos lado a lado que quebra em telas estreitas. */
export function LinhaCampos({ children }: { children: ReactNode }) {
  return <div className={estilos.linha}>{children}</div>
}
