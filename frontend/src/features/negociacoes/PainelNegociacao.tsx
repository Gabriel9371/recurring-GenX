import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import type { Negociacao } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoTexto } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { hojeISO, textoOpcional } from '../../lib/format'
import { CampoCliente } from '../clientes/CampoCliente'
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
    control,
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
        <Controller
          control={control}
          name="clienteId"
          rules={{ required: 'Escolha o cliente na lista.' }}
          render={({ field }) => (
            <CampoCliente
              ref={field.ref}
              valor={field.value}
              aoMudar={field.onChange}
              aoSair={field.onBlur}
              erro={errors.clienteId?.message}
              dica="O cliente não pode ser trocado depois."
              comInativos
            />
          )}
        />
      )}

      <CampoTexto
        rotulo="Título"
        placeholder="Ex.: Sistema e TEF para a loja nova"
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
