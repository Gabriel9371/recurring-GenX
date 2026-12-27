import { useState } from 'react'
import { useForm } from 'react-hook-form'
import type { Cliente, Negociacao } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoSelecao, CampoTexto } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { formatarDocumento } from '../../lib/documento'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { hojeISO, textoOpcional } from '../../lib/format'
import { useAtrasado } from '../../lib/useAtrasado'
import { useClientes } from '../clientes/hooks'
import { useSalvarNegociacao } from './hooks'

interface Valores {
  clienteId: string
  titulo: string
  dataInicio: string
  descricao: string
}

const CAMPOS = ['clienteId', 'titulo', 'dataInicio', 'descricao'] as const

function iniciais(negociacao?: Negociacao, clienteId?: number): Valores {
  return {
    clienteId: String(negociacao?.clienteId ?? clienteId ?? ''),
    titulo: negociacao?.titulo ?? '',
    dataInicio: negociacao?.dataInicio ?? hojeISO(),
    descricao: negociacao?.descricao ?? '',
  }
}

interface Props {
  aoFechar: () => void
  /** Ausente: negociação nova. */
  negociacao?: Negociacao
  /** Cliente pré-selecionado (negociação criada a partir do cliente). */
  cliente?: { id: number; nome: string }
  aoSalvar?: (negociacao: Negociacao) => void
}

/** Cadastro e edição de negociação. Montado só enquanto aberto: cada abertura começa limpa. */
export function PainelNegociacao({ aoFechar, negociacao, cliente, aoSalvar }: Props) {
  const { avisar } = useAvisos()
  const salvar = useSalvarNegociacao()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const clienteFixo = negociacao ? { id: negociacao.clienteId, nome: negociacao.clienteNome } : cliente
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<Valores>({ defaultValues: iniciais(negociacao, cliente?.id) })

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    const dados = {
      titulo: v.titulo.trim(),
      descricao: textoOpcional(v.descricao),
      dataInicio: v.dataInicio,
    }
    salvar.mutate(
      negociacao ? { id: negociacao.id, dados } : { dados: { ...dados, clienteId: Number(v.clienteId) } },
      {
        onSuccess: (salva) => {
          avisar(negociacao ? 'Negociação atualizada' : 'Negociação criada')
          aoFechar()
          aoSalvar?.(salva)
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, CAMPOS)),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo={negociacao ? 'Editar negociação' : 'Nova negociação'}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {negociacao ? 'Salvar alterações' : 'Criar negociação'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}

      {clienteFixo ? (
        <CampoTexto
          rotulo="Cliente"
          value={clienteFixo.nome}
          readOnly
          disabled
          dica={negociacao ? 'O cliente não muda depois que a negociação é criada.' : undefined}
        />
      ) : (
        <EscolhaCliente
          erro={errors.clienteId?.message}
          registrar={(aoMudar) => register('clienteId', { required: 'Escolha o cliente.', onChange: aoMudar })}
        />
      )}

      <CampoTexto
        rotulo="Título"
        autoComplete="off"
        erro={errors.titulo?.message}
        {...register('titulo', {
          validate: (v) => v.trim() !== '' || 'Informe o título.',
          maxLength: { value: 200, message: 'Use no máximo 200 caracteres.' },
        })}
      />
      <CampoTexto
        rotulo="Data de início"
        type="date"
        erro={errors.dataInicio?.message}
        {...register('dataInicio', { required: 'Informe a data de início.' })}
      />
      <CampoAreaTexto
        rotulo="Descrição"
        opcional
        rows={5}
        erro={errors.descricao?.message}
        {...register('descricao', { maxLength: { value: 5000, message: 'Use no máximo 5.000 caracteres.' } })}
      />
    </Painel>
  )
}

interface PropsEscolha {
  erro?: string
  registrar: (
    aoMudar: (evento: { target: { value: string } }) => void,
  ) => ReturnType<ReturnType<typeof useForm<Valores>>['register']>
}

/** Busca por nome e seleção. A API aceita clientes inativos; eles aparecem identificados. */
function EscolhaCliente({ erro, registrar }: PropsEscolha) {
  const [busca, setBusca] = useState('')
  const [escolhido, setEscolhido] = useState<Cliente>()
  const clientes = useClientes({ busca: useAtrasado(busca.trim()) || undefined, tamanho: 50 })
  const encontrados = clientes.data?.conteudo ?? []
  // o cliente escolhido continua na lista mesmo que uma nova busca não o traga
  const opcoes =
    escolhido && !encontrados.some((c) => c.id === escolhido.id) ? [escolhido, ...encontrados] : encontrados

  return (
    <>
      <CampoTexto
        rotulo="Buscar cliente"
        type="search"
        value={busca}
        onChange={(e) => setBusca(e.target.value)}
        placeholder="Nome ou CPF/CNPJ"
      />
      <CampoSelecao
        rotulo="Cliente"
        erro={erro}
        dica={
          clientes.isError ? 'Não foi possível carregar os clientes.' : 'O cliente não pode ser trocado depois.'
        }
        {...registrar((e) => setEscolhido(opcoes.find((c) => c.id === Number(e.target.value))))}
      >
        <option value="">
          {clientes.isPending ? 'Carregando…' : opcoes.length ? 'Escolha um cliente' : 'Nenhum cliente encontrado'}
        </option>
        {opcoes.map((c) => (
          <option key={c.id} value={c.id}>
            {c.nome}
            {c.documento ? ` (${formatarDocumento(c.documento)})` : ''}
            {c.ativo ? '' : ' (inativo)'}
          </option>
        ))}
      </CampoSelecao>
    </>
  )
}
