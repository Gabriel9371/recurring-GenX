import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import type { Contrato } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoEscolha, CampoMoeda, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { ListaDados } from '../../components/Secao'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { diaSeguinte, formatarData, formatarMoeda, hojeISO, lerMoeda, textoOpcional } from '../../lib/format'
import estilos from './contratos.module.css'
import { useRenovarContrato } from './hooks'
import { limiteTexto, validarFim, validarMoedaOpcional } from './validacao'

interface Valores {
  dataRenovacao: string
  periodoInicio: string
  tipoFim: 'COM_DATA' | 'SEM_DATA'
  periodoFim: string
  valorMensalidadeNovo: string
  observacao: string
  motivo: string
}

const CAMPOS = ['dataRenovacao', 'periodoInicio', 'periodoFim', 'valorMensalidadeNovo', 'observacao', 'motivo'] as const

/**
 * Renovação do contrato. Sem data de fim, a API apaga o fim atual: por isso
 * "sem data" é uma escolha explícita, e um campo vazio é tratado como falta.
 */
export function PainelRenovacao({ contrato, aoFechar }: { contrato: Contrato; aoFechar: () => void }) {
  const { avisar } = useAvisos()
  const renovar = useRenovarContrato(contrato)
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    getValues,
    control,
    formState: { errors },
  } = useForm<Valores>({
    defaultValues: {
      dataRenovacao: hojeISO(),
      periodoInicio: contrato.dataFim ? diaSeguinte(contrato.dataFim) : '',
      tipoFim: 'COM_DATA',
      periodoFim: '',
      valorMensalidadeNovo: '',
      observacao: '',
      motivo: '',
    },
  })
  const [tipoFim, periodoFim, textoValor] = useWatch({
    control,
    name: ['tipoFim', 'periodoFim', 'valorMensalidadeNovo'],
  })
  const semData = tipoFim === 'SEM_DATA'
  const novoValor = lerMoeda(textoValor)
  const reajuste = novoValor !== null && !Number.isNaN(novoValor)
  const fimAtual = contrato.dataFim ? formatarData(contrato.dataFim) : 'sem data de fim'
  const fimNovo = semData ? 'sem data de fim' : formatarData(periodoFim)

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    renovar.mutate(
      {
        dataRenovacao: v.dataRenovacao,
        periodoInicio: v.periodoInicio,
        periodoFim: v.tipoFim === 'SEM_DATA' ? null : v.periodoFim,
        valorMensalidadeNovo: lerMoeda(v.valorMensalidadeNovo),
        observacao: textoOpcional(v.observacao),
        motivo: textoOpcional(v.motivo),
      },
      {
        onSuccess: () => {
          avisar('Renovação registrada')
          aoFechar()
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, CAMPOS)),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo={`Renovar contrato #${contrato.id}`}
      descricao={`${contrato.clienteNome}, ${contrato.produtoNome}`}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Voltar</Botao>
          <Botao type="submit" variante="primario" ocupado={renovar.isPending}>
            Registrar renovação
          </Botao>
        </>
      }
    >
      {renovar.isError && <AlertaProblema erro={renovar.error} camposExibidos={camposDoServidor} />}
      <LinhaCampos>
        <CampoTexto
          rotulo="Data da renovação"
          type="date"
          erro={errors.dataRenovacao?.message}
          {...register('dataRenovacao', { required: 'Informe a data.' })}
        />
        <CampoTexto
          rotulo="Início do novo período"
          type="date"
          erro={errors.periodoInicio?.message}
          dica={contrato.dataFim ? 'Sugerido: dia seguinte ao fim atual.' : 'O contrato não tem fim definido.'}
          {...register('periodoInicio', { required: 'Informe o início do período.' })}
        />
      </LinhaCampos>

      <CampoEscolha
        rotulo="Fim do novo período"
        opcoes={[
          { valor: 'COM_DATA', texto: 'Definir data' },
          { valor: 'SEM_DATA', texto: 'Deixar sem data de fim' },
        ]}
        {...register('tipoFim')}
      />
      {semData ? (
        contrato.dataFim && (
          <div className={estilos.aviso} role="status">
            <p className={estilos.avisoTitulo}>A data de fim atual será removida</p>
            <p>O contrato deixa de terminar em {fimAtual} e fica sem data de fim.</p>
          </div>
        )
      ) : (
        <CampoTexto
          rotulo="Nova data de fim"
          type="date"
          erro={errors.periodoFim?.message}
          {...register('periodoFim', {
            validate: (t) =>
              t ? validarFim(t, getValues('periodoInicio')) : 'Informe a data ou escolha “Deixar sem data de fim”.',
          })}
        />
      )}

      <CampoMoeda
        rotulo="Nova mensalidade"
        opcional
        erro={errors.valorMensalidadeNovo?.message}
        dica={`Em branco, mantém o valor atual (${contrato.valorMensalidade === null ? 'não informado' : formatarMoeda(contrato.valorMensalidade)}).`}
        {...register('valorMensalidadeNovo', { validate: validarMoedaOpcional })}
      />
      <CampoAreaTexto
        rotulo="Observação"
        opcional
        rows={2}
        erro={errors.observacao?.message}
        dica="Fica guardada na renovação."
        {...register('observacao', { maxLength: limiteTexto })}
      />
      <CampoAreaTexto
        rotulo="Motivo"
        opcional
        rows={2}
        erro={errors.motivo?.message}
        dica="Aparece no histórico do contrato."
        {...register('motivo', { maxLength: limiteTexto })}
      />

      <section className={estilos.resultado} aria-label="Depois da renovação">
        <p className={estilos.resultadoTitulo}>Depois da renovação</p>
        <ListaDados
          itens={[
            {
              termo: 'Fim do contrato',
              largo: true,
              numerico: true,
              valor:
                !semData && !periodoFim
                  ? 'Falta informar a nova data'
                  : fimAtual === fimNovo
                    ? `Continua ${fimAtual}`
                    : `De ${fimAtual} para ${fimNovo}`,
            },
            {
              termo: 'Mensalidade',
              largo: true,
              numerico: true,
              valor: reajuste
                ? `De ${formatarMoeda(contrato.valorMensalidade)} para ${formatarMoeda(novoValor)}`
                : `Continua ${formatarMoeda(contrato.valorMensalidade)}`,
            },
          ]}
        />
        <p className={estilos.nota}>
          O status e a data de início do contrato não mudam. A renovação não pode ser editada nem excluída depois.
        </p>
      </section>
    </Painel>
  )
}
