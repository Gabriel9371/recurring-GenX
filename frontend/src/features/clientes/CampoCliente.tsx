import { useId, useState, type KeyboardEvent, type Ref } from 'react'
import type { Cliente } from '../../api/types'
import { CampoTexto } from '../../components/Campos'
import { formatarDocumento } from '../../lib/documento'
import { useAtrasado } from '../../lib/useAtrasado'
import estilos from './CampoCliente.module.css'
import { useClientes } from './hooks'

interface Props {
  /** Id do cliente escolhido, ou vazio. */
  valor: string
  aoMudar: (id: string) => void
  aoSair?: () => void
  erro?: string
  dica?: string
  /** Mostra também os inativos, identificados. */
  comInativos?: boolean
  ref?: Ref<HTMLInputElement>
}

/**
 * Escolha de cliente: digita-se nome ou CPF/CNPJ e escolhe-se na lista. Mudar o
 * texto desfaz a escolha, para nunca salvar um cliente diferente do que se lê.
 */
export function CampoCliente({ valor, aoMudar, aoSair, erro, dica, comInativos = false, ref }: Props) {
  const idLista = useId()
  const [texto, setTexto] = useState('')
  const [aberto, setAberto] = useState(false)
  const [ativa, setAtiva] = useState(-1)
  const clientes = useClientes({ busca: useAtrasado(texto.trim()) || undefined, tamanho: 20 })
  const opcoes = (clientes.data?.conteudo ?? []).filter((c) => comInativos || c.ativo)
  const idOpcao = (indice: number) => `${idLista}-${indice}`

  function escolher(cliente: Cliente) {
    setTexto(cliente.nome)
    setAberto(false)
    setAtiva(-1)
    aoMudar(String(cliente.id))
  }

  function aoTeclar(e: KeyboardEvent) {
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault()
      setAberto(true)
      if (opcoes.length === 0) return
      const proxima = e.key === 'ArrowDown' ? (ativa + 1) % opcoes.length : (ativa <= 0 ? opcoes.length : ativa) - 1
      setAtiva(proxima)
      document.getElementById(idOpcao(proxima))?.scrollIntoView({ block: 'nearest' })
    } else if (e.key === 'Enter' && aberto) {
      e.preventDefault()
      if (opcoes[ativa]) escolher(opcoes[ativa])
    } else if (e.key === 'Escape' && aberto) {
      // fecha só a lista, não o painel
      e.preventDefault()
      e.stopPropagation()
      setAberto(false)
    }
  }

  return (
    <div className={estilos.campo}>
      <CampoTexto
        ref={ref}
        rotulo="Cliente"
        role="combobox"
        autoComplete="off"
        aria-autocomplete="list"
        aria-expanded={aberto}
        aria-controls={aberto ? idLista : undefined}
        aria-activedescendant={aberto && opcoes[ativa] ? idOpcao(ativa) : undefined}
        placeholder="Digite o nome ou CPF/CNPJ"
        value={texto}
        erro={aberto ? undefined : erro}
        dica={aberto ? undefined : dica}
        onChange={(e) => {
          setTexto(e.target.value)
          setAberto(true)
          setAtiva(-1)
          if (valor) aoMudar('')
        }}
        onClick={() => setAberto(true)}
        onKeyDown={aoTeclar}
        onBlur={() => {
          setAberto(false)
          aoSair?.()
        }}
      />
      {aberto && (
        <ul id={idLista} role="listbox" aria-label="Clientes" className={estilos.lista}>
          {opcoes.map((c, i) => (
            <li
              key={c.id}
              id={idOpcao(i)}
              role="option"
              aria-selected={String(c.id) === valor}
              data-ativa={i === ativa || undefined}
              className={estilos.opcao}
              // mantém o foco no campo, para o clique não fechar a lista antes da escolha
              onMouseDown={(e) => e.preventDefault()}
              onClick={() => escolher(c)}
            >
              <span>
                {c.nome}
                {c.ativo ? '' : ' (inativo)'}
              </span>
              {c.documento && <span className={estilos.detalhe}>{formatarDocumento(c.documento)}</span>}
            </li>
          ))}
          {opcoes.length === 0 && (
            <li role="presentation" className={estilos.mensagem}>
              {clientes.isPending
                ? 'Carregando…'
                : clientes.isError
                  ? 'Não foi possível carregar os clientes.'
                  : 'Nenhum cliente encontrado. Cadastre em Clientes, no menu.'}
            </li>
          )}
        </ul>
      )}
    </div>
  )
}
