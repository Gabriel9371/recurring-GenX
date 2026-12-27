import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import type { Cliente, TipoPessoa } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoEscolha, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { documentoValido, formatarDocumento } from '../../lib/documento'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { textoOpcional } from '../../lib/format'
import { useSalvarCliente } from './hooks'

interface Valores {
  tipoPessoa: TipoPessoa
  nome: string
  documento: string
  email: string
  telefone: string
  observacao: string
}

const CAMPOS = ['tipoPessoa', 'nome', 'documento', 'email', 'telefone', 'observacao'] as const

function valoresIniciais(cliente?: Cliente): Valores {
  return {
    tipoPessoa: cliente?.tipoPessoa ?? 'FISICA',
    nome: cliente?.nome ?? '',
    documento: cliente?.documento ? formatarDocumento(cliente.documento) : '',
    email: cliente?.email ?? '',
    telefone: cliente?.telefone ?? '',
    observacao: cliente?.observacao ?? '',
  }
}

interface Props {
  aoFechar: () => void
  /** Ausente: cadastro novo. */
  cliente?: Cliente
  aoSalvar?: (cliente: Cliente) => void
}

/** Cadastro e edição de cliente. Montado só enquanto aberto: cada abertura começa limpa. */
export function PainelCliente({ aoFechar, cliente, aoSalvar }: Props) {
  const { avisar } = useAvisos()
  const salvar = useSalvarCliente()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    setValue,
    control,
    formState: { errors },
  } = useForm<Valores>({ defaultValues: valoresIniciais(cliente) })

  const juridica = useWatch({ control, name: 'tipoPessoa' }) === 'JURIDICA'

  const enviar = handleSubmit((valores) => {
    setCamposDoServidor([])
    salvar.mutate(
      {
        id: cliente?.id,
        dados: {
          tipoPessoa: valores.tipoPessoa,
          nome: valores.nome.trim(),
          documento: textoOpcional(valores.documento),
          email: textoOpcional(valores.email),
          telefone: textoOpcional(valores.telefone),
          observacao: textoOpcional(valores.observacao),
        },
      },
      {
        onSuccess: (salvo) => {
          avisar(cliente ? 'Cliente atualizado' : 'Cliente cadastrado')
          aoFechar()
          aoSalvar?.(salvo)
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, CAMPOS)),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo={cliente ? 'Editar cliente' : 'Novo cliente'}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {cliente ? 'Salvar alterações' : 'Cadastrar cliente'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}
      <CampoEscolha
        rotulo="Tipo de pessoa"
        opcoes={[
          { valor: 'FISICA', texto: 'Pessoa física' },
          { valor: 'JURIDICA', texto: 'Pessoa jurídica' },
        ]}
        {...register('tipoPessoa', { required: true })}
      />
      <CampoTexto
        rotulo={juridica ? 'Razão social ou nome fantasia' : 'Nome'}
        autoComplete="off"
        erro={errors.nome?.message}
        {...register('nome', {
          validate: (v) => v.trim() !== '' || 'Informe o nome.',
          maxLength: { value: 200, message: 'Use no máximo 200 caracteres.' },
        })}
      />
      <CampoTexto
        rotulo={juridica ? 'CNPJ' : 'CPF'}
        opcional
        autoComplete="off"
        erro={errors.documento?.message}
        dica="Precisa ser único entre os clientes."
        {...register('documento', {
          maxLength: { value: 20, message: 'Use no máximo 20 caracteres.' },
          onBlur: (e) => setValue('documento', formatarDocumento(e.target.value)),
          validate: (v, { tipoPessoa }) =>
            v.trim() === '' ||
            documentoValido(v, tipoPessoa) ||
            // um número antigo inválido não impede corrigir o resto do cadastro
            (tipoPessoa === cliente?.tipoPessoa && !!cliente.documento && v === formatarDocumento(cliente.documento)) ||
            `${tipoPessoa === 'JURIDICA' ? 'CNPJ' : 'CPF'} inválido. Confira os números.`,
        })}
      />
      <LinhaCampos>
        <CampoTexto
          rotulo="E-mail"
          type="email"
          opcional
          autoComplete="off"
          erro={errors.email?.message}
          {...register('email', {
            maxLength: { value: 254, message: 'Use no máximo 254 caracteres.' },
            pattern: { value: /^$|^\S+@\S+\.\S+$/, message: 'Informe um e-mail válido.' },
          })}
        />
        <CampoTexto
          rotulo="Telefone"
          type="tel"
          opcional
          autoComplete="off"
          erro={errors.telefone?.message}
          {...register('telefone', { maxLength: { value: 20, message: 'Use no máximo 20 caracteres.' } })}
        />
      </LinhaCampos>
      <CampoAreaTexto
        rotulo="Observação"
        opcional
        erro={errors.observacao?.message}
        {...register('observacao', { maxLength: { value: 5000, message: 'Use no máximo 5.000 caracteres.' } })}
      />
    </Painel>
  )
}
