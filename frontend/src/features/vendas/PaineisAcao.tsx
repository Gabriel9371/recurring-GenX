/*
 * Painéis de ação da venda. Cada painel é montado só enquanto aberto
 * (o componente pai decide quando renderizá-lo), então o formulário e a
 * mutação começam limpos a cada abertura, sem efeitos de reinício.
 */
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { Link } from 'react-router'
import type { CancelamentoRequest, ParcelaComissao, Recebimento, SituacaoParcela, Venda } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoMoeda, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import {
  descreverPrevisao,
  formatarData,
  formatarMoeda,
  hojeISO,
  lerMoeda,
  moedaParaCampo,
  textoOpcional,
} from '../../lib/format'
import { BASE_CALCULO } from '../../lib/labels'
import { descreverCalculo, situacaoRegra } from '../produtos/apresentacao'
import { useRegras } from '../produtos/hooks'
import {
  useAtualizarObservacao,
  useFecharVenda,
  usePerderVenda,
  useRegistrarEstorno,
  useRegistrarRecebimento,
  useRegraVigente,
} from './hooks'
import { descreverParcelas, preverComissao } from './previsao'
import estilos from './vendas.module.css'

const exigirData = (texto: string) => /^\d{4}-\d{2}-\d{2}$/.test(texto) || 'Informe a data.'

const exigirValorPositivo = (texto: string) => {
  const valor = lerMoeda(texto)
  if (valor === null) return 'Informe o valor.'
  if (Number.isNaN(valor)) return 'Use um valor como 1.500,00 (até duas casas decimais).'
  return valor > 0 || 'O valor precisa ser maior que zero.'
}

const limiteTexto = { value: 5000, message: 'Use no máximo 5.000 caracteres.' }

// ------------------------------------------------------------ fechar venda

interface ValoresFechar {
  dataVenda: string
  dataFechamento: string
}

export function PainelFecharVenda({ venda, aoFechar }: { venda: Venda; aoFechar: () => void }) {
  const { avisar } = useAvisos()
  const fechar = useFecharVenda(venda.id)
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    control,
    formState: { errors },
  } = useForm<ValoresFechar>({
    defaultValues: { dataVenda: venda.dataVenda ?? hojeISO(), dataFechamento: hojeISO() },
  })

  const [dataVenda, dataFechamento] = useWatch({ control, name: ['dataVenda', 'dataFechamento'] })
  const regra = useRegraVigente(venda.produtoId, dataVenda)
  const regras = useRegras(venda.produtoId)
  const mensal = regras.data?.find((r) => r.recorrente && situacaoRegra(r, dataVenda).texto === 'Em vigor')

  const previsao = regra.data && dataFechamento ? preverComissao(regra.data, venda, dataFechamento) : null

  const enviar = handleSubmit((v) => {
    fechar.mutate(v, {
      onSuccess: () => {
        avisar('Venda fechada. Sua comissão foi calculada')
        aoFechar()
      },
      onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, ['dataVenda', 'dataFechamento'])),
    })
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo="Fechar venda"
      descricao={`${venda.produtoNome} para ${venda.clienteNome}. Feche quando o cliente confirmar a compra.`}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={fechar.isPending}>
            Fechar venda
          </Botao>
        </>
      }
    >
      {fechar.isError && <AlertaProblema erro={fechar.error} camposExibidos={camposDoServidor} />}
      <LinhaCampos>
        <CampoTexto
          rotulo="Data da venda"
          type="date"
          dica="Quando o cliente confirmou."
          erro={errors.dataVenda?.message}
          {...register('dataVenda', { validate: exigirData })}
        />
        <CampoTexto
          rotulo="Data de fechamento"
          type="date"
          dica="Define a data do primeiro recebimento."
          erro={errors.dataFechamento?.message}
          {...register('dataFechamento', { validate: exigirData })}
        />
      </LinhaCampos>

      {regra.isFetching && !regra.data ? (
        <p className={estilos.nota}>Calculando sua comissão…</p>
      ) : regra.isError ? (
        <AlertaProblema erro={regra.error} titulo="Não foi possível consultar sua comissão" />
      ) : regra.data === null ? (
        <div className={estilos.previa} data-tom="alerta">
          <p className={estilos.previaTitulo}>
            {mensal ? 'Nenhuma comissão pela venda' : 'Falta dizer quanto você ganha com este produto'}
          </p>
          <p>
            {mensal
              ? `Em ${formatarData(dataVenda)}, ${venda.produtoNome} só tem comissão mensal. Se você também recebe pela venda ou pela adesão, cadastre essa regra antes de fechar.`
              : `${venda.produtoNome} não tem regra de comissão para ${formatarData(dataVenda)}, e sem ela a venda não pode ser fechada.`}
          </p>
          <p>
            <Link to={`/produtos/${venda.produtoId}`}>Cadastrar comissão de {venda.produtoNome}</Link>
          </p>
        </div>
      ) : regra.data && previsao ? (
        <div className={estilos.previa}>
          <p>Você vai receber</p>
          <p className={estilos.previaValor}>{formatarMoeda(previsao.total)}</p>
          <p>{descreverParcelas(previsao)}</p>
          <p className={estilos.nota}>Regra usada: {descreverCalculo(regra.data)}.</p>
        </div>
      ) : regra.data && dataFechamento ? (
        <div className={estilos.previa} data-tom="alerta">
          <p className={estilos.previaTitulo}>Não dá para calcular sua comissão</p>
          <p>
            A regra deste produto usa: {BASE_CALCULO[regra.data.baseCalculo].toLowerCase()}. Edite a venda e confira esse
            valor antes de fechar.
          </p>
        </div>
      ) : null}
      {mensal && (
        <p className={estilos.nota}>
          E mais {descreverCalculo(mensal)}, enquanto o contrato estiver ativo.
        </p>
      )}
    </Painel>
  )
}

// ------------------------------------------------- cancelamento (genérico)

interface ValoresCancelamento {
  dataCancelamento: string
  motivo: string
}

interface PropsCancelamento {
  aoFechar: () => void
  titulo: string
  descricao: string
  textoBotao: string
  textoSucesso: string
  executar: (dados: CancelamentoRequest) => Promise<unknown>
}

/** Cancelamento com data e motivo (venda ou comissão). */
export function PainelCancelamento({ aoFechar, titulo, descricao, textoBotao, textoSucesso, executar }: PropsCancelamento) {
  const { avisar } = useAvisos()
  const [erro, setErro] = useState<unknown>(null)
  const [enviando, setEnviando] = useState(false)
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<ValoresCancelamento>({ defaultValues: { dataCancelamento: hojeISO(), motivo: '' } })

  const enviar = handleSubmit(async (v) => {
    setErro(null)
    setEnviando(true)
    try {
      await executar({ dataCancelamento: v.dataCancelamento, motivo: v.motivo.trim() })
      avisar(textoSucesso)
      aoFechar()
    } catch (e) {
      setErro(e)
      setCamposDoServidor(aplicarErrosDoServidor(e, setError, ['dataCancelamento', 'motivo']))
    } finally {
      setEnviando(false)
    }
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo={titulo}
      descricao={descricao}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Voltar</Botao>
          <Botao type="submit" variante="perigo" ocupado={enviando}>
            {textoBotao}
          </Botao>
        </>
      }
    >
      {erro !== null && <AlertaProblema erro={erro} camposExibidos={camposDoServidor} />}
      <CampoTexto
        rotulo="Data do cancelamento"
        type="date"
        erro={errors.dataCancelamento?.message}
        {...register('dataCancelamento', { validate: exigirData })}
      />
      <CampoAreaTexto
        rotulo="Motivo"
        erro={errors.motivo?.message}
        {...register('motivo', {
          validate: (t) => t.trim() !== '' || 'Informe o motivo.',
          maxLength: limiteTexto,
        })}
      />
    </Painel>
  )
}

// --------------------------------------------------------- marcar perdida

export function PainelPerderVenda({ venda, aoFechar }: { venda: Venda; aoFechar: () => void }) {
  const { avisar } = useAvisos()
  const perder = usePerderVenda(venda.id)

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      forma="central"
      titulo="Marcar venda como perdida?"
      descricao="Uma venda perdida não pode voltar para negociação nem ser fechada."
      rodape={
        <>
          <Botao onClick={aoFechar}>Voltar</Botao>
          <Botao
            variante="perigo"
            ocupado={perder.isPending}
            onClick={() =>
              perder.mutate(undefined, {
                onSuccess: () => {
                  avisar('Venda marcada como perdida')
                  aoFechar()
                },
              })
            }
          >
            Marcar como perdida
          </Botao>
        </>
      }
    >
      {perder.isError ? (
        <AlertaProblema erro={perder.error} />
      ) : (
        <p>
          Venda #{venda.id}, {venda.produtoNome} para {venda.clienteNome}.
        </p>
      )}
    </Painel>
  )
}

// -------------------------------------------------- registrar recebimento

interface ValoresRecebimento {
  valor: string
  dataRecebimento: string
  observacao: string
}

interface PropsRecebimento {
  parcela: ParcelaComissao
  situacao: SituacaoParcela | undefined
  totalParcelas: number
  aoFechar: () => void
}

export function PainelRecebimento({ parcela, situacao, totalParcelas, aoFechar }: PropsRecebimento) {
  const { avisar } = useAvisos()
  const registrar = useRegistrarRecebimento()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<ValoresRecebimento>({
    defaultValues: {
      // sugere o saldo restante informado pela API
      valor: situacao && situacao.saldoRestante > 0 ? moedaParaCampo(situacao.saldoRestante) : '',
      dataRecebimento: hojeISO(),
      observacao: '',
    },
  })

  const enviar = handleSubmit((v) => {
    registrar.mutate(
      {
        parcelaComissaoId: parcela.id,
        valor: lerMoeda(v.valor) ?? 0,
        dataRecebimento: v.dataRecebimento,
        observacao: textoOpcional(v.observacao),
      },
      {
        onSuccess: () => {
          avisar(`Recebimento registrado na parcela ${parcela.numero}`)
          aoFechar()
        },
        onError: (erro) =>
          setCamposDoServidor(aplicarErrosDoServidor(erro, setError, ['valor', 'dataRecebimento', 'observacao'])),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo="Registrar recebimento"
      descricao={`Parcela ${parcela.numero} de ${totalParcelas}, ${descreverPrevisao(parcela.dataPrevistaPagamento)}`}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={registrar.isPending}>
            Registrar recebimento
          </Botao>
        </>
      }
    >
      {registrar.isError && <AlertaProblema erro={registrar.error} camposExibidos={camposDoServidor} />}
      {situacao && (
        <dl className={estilos.destaque}>
          <div className={estilos.valorDestaque}>
            <dt>Valor da parcela</dt>
            <dd>{formatarMoeda(situacao.valorParcela)}</dd>
          </div>
          <div className={estilos.valorDestaque}>
            <dt>Já recebido</dt>
            <dd>{formatarMoeda(situacao.valorRecebidoLiquido)}</dd>
          </div>
          <div className={estilos.valorDestaque}>
            <dt>Falta receber</dt>
            <dd>{formatarMoeda(situacao.saldoRestante)}</dd>
          </div>
        </dl>
      )}
      <LinhaCampos>
        <CampoMoeda
          rotulo="Valor recebido"
          erro={errors.valor?.message}
          {...register('valor', { validate: exigirValorPositivo })}
        />
        <CampoTexto
          rotulo="Data do recebimento"
          type="date"
          erro={errors.dataRecebimento?.message}
          {...register('dataRecebimento', { validate: exigirData })}
        />
      </LinhaCampos>
      <CampoAreaTexto
        rotulo="Observação"
        opcional
        erro={errors.observacao?.message}
        {...register('observacao', { maxLength: limiteTexto })}
      />
    </Painel>
  )
}

// ------------------------------------------------------ registrar estorno

interface ValoresEstorno {
  valor: string
  dataEstorno: string
  motivo: string
}

export function PainelEstorno({ recebimento, aoFechar }: { recebimento: Recebimento; aoFechar: () => void }) {
  const { avisar } = useAvisos()
  const registrar = useRegistrarEstorno()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<ValoresEstorno>({
    defaultValues: {
      valor: recebimento.valorLiquido > 0 ? moedaParaCampo(recebimento.valorLiquido) : '',
      dataEstorno: hojeISO(),
      motivo: '',
    },
  })

  const enviar = handleSubmit((v) => {
    registrar.mutate(
      {
        recebimentoId: recebimento.id,
        valor: lerMoeda(v.valor) ?? 0,
        dataEstorno: v.dataEstorno,
        motivo: v.motivo.trim(),
      },
      {
        onSuccess: () => {
          avisar('Estorno registrado')
          aoFechar()
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, ['valor', 'dataEstorno', 'motivo'])),
      },
    )
  })

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo="Registrar estorno"
      descricao={`Recebimento de ${formatarMoeda(recebimento.valor)} em ${formatarData(recebimento.dataRecebimento)}, parcela ${recebimento.parcelaNumero}`}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="perigo" ocupado={registrar.isPending}>
            Registrar estorno
          </Botao>
        </>
      }
    >
      {registrar.isError && <AlertaProblema erro={registrar.error} camposExibidos={camposDoServidor} />}
      <p className={estilos.nota}>
        Ainda pode ser estornado deste recebimento: <span className="num">{formatarMoeda(recebimento.valorLiquido)}</span>.
      </p>
      <LinhaCampos>
        <CampoMoeda
          rotulo="Valor estornado"
          erro={errors.valor?.message}
          {...register('valor', { validate: exigirValorPositivo })}
        />
        <CampoTexto
          rotulo="Data do estorno"
          type="date"
          erro={errors.dataEstorno?.message}
          {...register('dataEstorno', { validate: exigirData })}
        />
      </LinhaCampos>
      <CampoAreaTexto
        rotulo="Motivo"
        erro={errors.motivo?.message}
        {...register('motivo', {
          validate: (t) => t.trim() !== '' || 'Informe o motivo.',
          maxLength: limiteTexto,
        })}
      />
    </Painel>
  )
}

// -------------------------------------------------------------- observação

export function PainelObservacao({ venda, aoFechar }: { venda: Venda; aoFechar: () => void }) {
  const { avisar } = useAvisos()
  const salvar = useAtualizarObservacao(venda.id)
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<{ observacao: string }>({ defaultValues: { observacao: venda.observacao ?? '' } })

  const enviar = handleSubmit((v) =>
    salvar.mutate(textoOpcional(v.observacao), {
      onSuccess: () => {
        avisar('Observação salva')
        aoFechar()
      },
    }),
  )

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo="Observação da venda"
      descricao="A observação pode ser editada em qualquer status."
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            Salvar observação
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} />}
      <CampoAreaTexto
        rotulo="Observação"
        rows={6}
        erro={errors.observacao?.message}
        {...register('observacao', { maxLength: limiteTexto })}
      />
    </Painel>
  )
}
