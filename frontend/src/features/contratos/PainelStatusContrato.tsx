import { useState } from 'react'
import { useForm } from 'react-hook-form'
import type { Contrato, StatusContrato } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { ListaDados } from '../../components/Secao'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { formatarMoeda, textoOpcional } from '../../lib/format'
import type { AcaoContrato } from './acoes'
import { descreverVencimento, descreverVigencia } from './apresentacao'
import estilos from './contratos.module.css'
import { useAlterarStatusContrato } from './hooks'
import { limiteTexto } from './validacao'

export type AcaoStatus = Extract<AcaoContrato, 'ativar' | 'reativar' | 'suspender' | 'cancelar'>

const TEXTOS: Record<
  AcaoStatus,
  { status: StatusContrato; titulo: string; descricao: string; botao: string; sucesso: string }
> = {
  ativar: {
    status: 'ATIVO',
    titulo: 'Ativar contrato?',
    descricao: 'A partir da ativação, o sistema gera sua comissão de cada mês. Confira os dados.',
    botao: 'Ativar contrato',
    sucesso: 'Contrato ativado',
  },
  reativar: {
    status: 'ATIVO',
    titulo: 'Reativar contrato?',
    descricao: 'O contrato volta a ficar ativo com os dados abaixo.',
    botao: 'Reativar contrato',
    sucesso: 'Contrato reativado',
  },
  suspender: {
    status: 'SUSPENSO',
    titulo: 'Suspender contrato?',
    descricao: 'Os dados são mantidos e o contrato pode ser reativado depois.',
    botao: 'Suspender contrato',
    sucesso: 'Contrato suspenso',
  },
  cancelar: {
    status: 'CANCELADO',
    titulo: 'Cancelar contrato?',
    descricao: 'O cancelamento é definitivo: depois dele, o contrato fica só para consulta. A comissão mensal que ainda não venceu também é cancelada.',
    botao: 'Cancelar contrato',
    sucesso: 'Contrato cancelado',
  },
}

interface Props {
  acao: AcaoStatus
  contrato: Contrato
  aoFechar: () => void
  aoInformarVencimento: () => void
}

/** Confirmação das mudanças de status, com motivo opcional para o histórico. */
export function PainelStatusContrato({ acao, contrato, aoFechar, aoInformarVencimento }: Props) {
  const { avisar } = useAvisos()
  const alterar = useAlterarStatusContrato(contrato.id)
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<{ motivo: string }>({ defaultValues: { motivo: '' } })
  const textos = TEXTOS[acao]
  const faltaVencimento = acao !== 'cancelar' && contrato.diaVencimento === null

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    alterar.mutate(
      { status: textos.status, motivo: textoOpcional(v.motivo) },
      {
        onSuccess: () => {
          avisar(textos.sucesso)
          aoFechar()
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, ['motivo'])),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      forma="central"
      titulo={textos.titulo}
      descricao={textos.descricao}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Voltar</Botao>
          {faltaVencimento ? (
            <Botao variante="primario" onClick={aoInformarVencimento}>
              Informar dia de vencimento
            </Botao>
          ) : (
            <Botao type="submit" variante={acao === 'cancelar' ? 'perigo' : 'primario'} ocupado={alterar.isPending}>
              {textos.botao}
            </Botao>
          )}
        </>
      }
    >
      {alterar.isError && <AlertaProblema erro={alterar.error} camposExibidos={camposDoServidor} />}
      <ListaDados
        itens={[
          { termo: 'Cliente', valor: contrato.clienteNome },
          { termo: 'Mensalidade', valor: formatarMoeda(contrato.valorMensalidade), numerico: true },
          { termo: 'Vencimento', valor: descreverVencimento(contrato.diaVencimento), numerico: true },
          { termo: 'Período', valor: descreverVigencia(contrato), numerico: true },
        ]}
      />
      {faltaVencimento ? (
        <div className={estilos.aviso}>
          <p className={estilos.avisoTitulo}>Falta o dia de vencimento</p>
          <p>Um contrato só pode ficar ativo com o dia de vencimento preenchido.</p>
        </div>
      ) : (
        <CampoAreaTexto
          rotulo="Motivo"
          opcional
          rows={2}
          erro={errors.motivo?.message}
          dica="Aparece no histórico do contrato."
          {...register('motivo', { maxLength: limiteTexto })}
        />
      )}
    </Painel>
  )
}
