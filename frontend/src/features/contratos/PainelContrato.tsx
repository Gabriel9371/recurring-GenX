import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import type { Contrato, Venda } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoMoeda, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { lerMoeda, moedaParaCampo, textoOpcional } from '../../lib/format'
import { useSalvarContrato } from './hooks'
import { limiteTexto, validarDia, validarFim, validarMoedaOpcional } from './validacao'

interface Valores {
  valorMensalidade: string
  diaVencimento: string
  dataInicio: string
  dataFim: string
  observacao: string
  motivo: string
}

const CAMPOS = ['valorMensalidade', 'diaVencimento', 'dataInicio', 'dataFim', 'observacao', 'motivo'] as const

type Props = {
  aoFechar: () => void
  aoSalvar?: (contrato: Contrato) => void
  /** Leva o foco ao dia de vencimento (quando ele falta para ativar). */
  pedirVencimento?: boolean
} & ({ contrato: Contrato; venda?: undefined } | { contrato?: undefined; venda: Venda })

/** Criação (a partir da venda) e edição. Montado só enquanto aberto: cada abertura começa limpa. */
export function PainelContrato({ aoFechar, aoSalvar, contrato, venda, pedirVencimento = false }: Props) {
  const { avisar } = useAvisos()
  const salvar = useSalvarContrato()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const origem = contrato ?? venda
  const {
    register,
    handleSubmit,
    setError,
    getValues,
    setFocus,
    formState: { errors },
  } = useForm<Valores>({
    defaultValues: {
      valorMensalidade: moedaParaCampo(origem.valorMensalidade),
      diaVencimento: contrato?.diaVencimento ? String(contrato.diaVencimento) : '',
      dataInicio: contrato?.dataInicio ?? '',
      dataFim: contrato?.dataFim ?? '',
      observacao: contrato?.observacao ?? '',
      motivo: '',
    },
  })
  // depois do efeito do Painel: ao abrir, o <dialog> leva o foco ao primeiro controle
  useEffect(() => {
    if (pedirVencimento) setFocus('diaVencimento')
  }, [pedirVencimento, setFocus])

  const exigeVencimento = pedirVencimento || contrato?.status === 'ATIVO' || contrato?.status === 'SUSPENSO'

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    const dados = {
      dataInicio: v.dataInicio || null,
      dataFim: v.dataFim || null,
      valorMensalidade: lerMoeda(v.valorMensalidade),
      diaVencimento: v.diaVencimento.trim() ? Number(v.diaVencimento) : null,
      observacao: textoOpcional(v.observacao),
    }
    salvar.mutate(
      contrato
        ? { id: contrato.id, dados: { ...dados, motivo: textoOpcional(v.motivo) } }
        : { dados: { ...dados, vendaId: venda.id } },
      {
        onSuccess: (salvo) => {
          avisar(contrato ? 'Contrato atualizado' : 'Contrato criado')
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
      titulo={contrato ? `Editar contrato #${contrato.id}` : 'Criar contrato'}
      descricao={
        contrato
          ? `${contrato.clienteNome}, ${contrato.produtoNome}`
          : `${venda.clienteNome}, ${venda.produtoNome}. Depois de criar, ative o contrato para começar a contar a comissão mensal.`
      }
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Voltar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {contrato ? 'Salvar alterações' : 'Criar contrato'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}
      <LinhaCampos>
        <CampoMoeda
          rotulo="Mensalidade"
          opcional
          erro={errors.valorMensalidade?.message}
          dica={!contrato && venda.valorMensalidade !== null ? 'Sugerida pelo valor da venda.' : undefined}
          {...register('valorMensalidade', { validate: validarMoedaOpcional })}
        />
        <CampoTexto
          rotulo="Dia de vencimento"
          inputMode="numeric"
          autoComplete="off"
          placeholder="1 a 31"
          opcional={!exigeVencimento}
          erro={errors.diaVencimento?.message}
          dica={contrato ? undefined : 'Necessário para ativar.'}
          {...register('diaVencimento', { validate: (t) => validarDia(t, exigeVencimento) })}
        />
      </LinhaCampos>
      <LinhaCampos>
        <CampoTexto
          rotulo="Início do contrato"
          type="date"
          opcional
          erro={errors.dataInicio?.message}
          {...register('dataInicio')}
        />
        <CampoTexto
          rotulo="Fim do contrato"
          type="date"
          opcional
          erro={errors.dataFim?.message}
          {...register('dataFim', { validate: (t) => validarFim(t, getValues('dataInicio')) })}
        />
      </LinhaCampos>
      <CampoAreaTexto
        rotulo="Observação"
        opcional
        erro={errors.observacao?.message}
        {...register('observacao', { maxLength: limiteTexto })}
      />
      {contrato && (
        <CampoAreaTexto
          rotulo="Motivo da alteração"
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
