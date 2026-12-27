import { useState } from 'react'
import { useForm } from 'react-hook-form'
import type { Categoria } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoTexto } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { textoOpcional } from '../../lib/format'
import { useSalvarCategoria } from './hooks'

interface Valores {
  nome: string
  descricao: string
}

/** Cadastro e edição de categoria. Montado só enquanto aberto: cada abertura começa limpa. */
export function PainelCategoria({ categoria, aoFechar }: { categoria?: Categoria; aoFechar: () => void }) {
  const { avisar } = useAvisos()
  const salvar = useSalvarCategoria()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<Valores>({ defaultValues: { nome: categoria?.nome ?? '', descricao: categoria?.descricao ?? '' } })

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    salvar.mutate(
      { id: categoria?.id, dados: { nome: v.nome.trim(), descricao: textoOpcional(v.descricao) } },
      {
        onSuccess: () => {
          avisar(categoria ? 'Categoria atualizada' : 'Categoria cadastrada')
          aoFechar()
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, ['nome', 'descricao'])),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo={categoria ? 'Editar categoria' : 'Nova categoria'}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {categoria ? 'Salvar alterações' : 'Cadastrar categoria'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}
      <CampoTexto
        rotulo="Nome"
        autoComplete="off"
        erro={errors.nome?.message}
        {...register('nome', {
          validate: (v) => v.trim() !== '' || 'Informe o nome.',
          maxLength: { value: 100, message: 'Use no máximo 100 caracteres.' },
        })}
      />
      <CampoAreaTexto
        rotulo="Descrição"
        opcional
        erro={errors.descricao?.message}
        {...register('descricao', { maxLength: { value: 5000, message: 'Use no máximo 5.000 caracteres.' } })}
      />
    </Painel>
  )
}
