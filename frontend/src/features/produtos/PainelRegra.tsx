import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import type {
  BaseCalculoComissao,
  ModeloCobranca,
  Produto,
  RegraComissao,
  TipoCalculoComissao,
} from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoEscolha, CampoMoeda, CampoSelecao, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { formatarData, hojeISO, lerMoeda, moedaParaCampo, textoOpcional } from '../../lib/format'
import { BASE_CALCULO, TIPO_CALCULO } from '../../lib/labels'
import { useSalvarRegra } from './hooks'
import { descreverCalculo } from './apresentacao'
import { lerPercentual, percentualParaCampo } from './percentual'
import estilos from './produtos.module.css'

/** Bases que existem em cada modelo de cobrança; o banco recusa as demais. */
const BASES_DO_MODELO: Record<ModeloCobranca, BaseCalculoComissao[]> = {
  UNICA: ['VALOR_UNICO'],
  RECORRENTE: ['MENSALIDADE'],
  INICIAL_RECORRENTE: ['ADESAO', 'MENSALIDADE'],
}

interface Valores {
  nome: string
  descricao: string
  frequencia: 'FECHAMENTO' | 'MENSAL'
  baseCalculo: BaseCalculoComissao
  tipoCalculo: TipoCalculoComissao
  percentual: string
  valorFixo: string
  quantidadeParcelas: string
  vigenciaInicio: string
  vigenciaFim: string
}

const CAMPOS = [
  'nome',
  'descricao',
  'baseCalculo',
  'tipoCalculo',
  'percentual',
  'valorFixo',
  'quantidadeParcelas',
  'vigenciaInicio',
  'vigenciaFim',
] as const

const ehData = (texto: string) => /^\d{4}-\d{2}-\d{2}$/.test(texto)

function validarPercentual(texto: string) {
  const valor = lerPercentual(texto)
  if (valor === null) return 'Informe o percentual.'
  if (Number.isNaN(valor)) return 'Use um percentual como 12,5 (até quatro casas decimais).'
  return (valor > 0 && valor <= 100) || 'O percentual precisa ser maior que 0 e no máximo 100.'
}

function validarValorFixo(texto: string) {
  const valor = lerMoeda(texto)
  if (valor === null) return 'Informe o valor.'
  if (Number.isNaN(valor)) return 'Use um valor como 1.500,00 (até duas casas decimais).'
  return valor > 0 || 'O valor precisa ser maior que zero.'
}

function validarParcelas(texto: string) {
  const valor = Number(texto)
  return (/^\d+$/.test(texto.trim()) && valor >= 1 && valor <= 120) || 'Informe um número de 1 a 120.'
}

interface Props {
  produto: Produto
  /** Ausente: regra nova. */
  regra?: RegraComissao
  aoFechar: () => void
}

/** Cadastro e edição de regra de comissão. Depois de usada, o cálculo da regra fica congelado. */
export function PainelRegra({ produto, regra, aoFechar }: Props) {
  const { avisar } = useAvisos()
  const salvar = useSalvarRegra(produto.id)
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const bases = BASES_DO_MODELO[produto.modeloCobranca]
  const congelada = regra?.usada ?? false
  const {
    register,
    handleSubmit,
    setError,
    getValues,
    control,
    formState: { errors },
  } = useForm<Valores>({
    defaultValues: {
      nome: regra?.nome ?? '',
      descricao: regra?.descricao ?? '',
      frequencia: regra?.recorrente ? 'MENSAL' : 'FECHAMENTO',
      baseCalculo: regra?.baseCalculo ?? bases[0],
      tipoCalculo: regra?.tipoCalculo ?? 'PERCENTUAL',
      percentual: percentualParaCampo(regra?.percentual),
      valorFixo: moedaParaCampo(regra?.valorFixo),
      quantidadeParcelas: String(regra?.quantidadeParcelas ?? 1),
      vigenciaInicio: regra?.vigenciaInicio ?? hojeISO(),
      vigenciaFim: regra?.vigenciaFim ?? '',
    },
  })
  const [tipo, frequencia] = useWatch({ control, name: ['tipoCalculo', 'frequencia'] })
  const mensal = frequencia === 'MENSAL'

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    // regra usada: reenvia o cálculo como veio da API, sem passar pelos campos
    const calculo =
      regra && congelada
        ? {
            baseCalculo: regra.baseCalculo,
            tipoCalculo: regra.tipoCalculo,
            percentual: regra.percentual,
            valorFixo: regra.valorFixo,
            quantidadeParcelas: regra.quantidadeParcelas,
            vigenciaInicio: regra.vigenciaInicio,
            recorrente: regra.recorrente,
          }
        : {
            // a comissão mensal é sempre sobre a mensalidade, uma parcela por mês
            baseCalculo: v.frequencia === 'MENSAL' ? ('MENSALIDADE' as const) : v.baseCalculo,
            tipoCalculo: v.tipoCalculo,
            percentual: v.tipoCalculo === 'PERCENTUAL' ? lerPercentual(v.percentual) : null,
            valorFixo: v.tipoCalculo === 'VALOR_FIXO' ? lerMoeda(v.valorFixo) : null,
            quantidadeParcelas: v.frequencia === 'MENSAL' ? 1 : Number(v.quantidadeParcelas),
            vigenciaInicio: v.vigenciaInicio,
            recorrente: v.frequencia === 'MENSAL',
          }
    salvar.mutate(
      {
        id: regra?.id,
        dados: {
          ...calculo,
          nome: v.nome.trim(),
          descricao: textoOpcional(v.descricao),
          vigenciaFim: v.vigenciaFim || null,
        },
      },
      {
        onSuccess: () => {
          avisar(regra ? 'Regra atualizada' : 'Regra cadastrada')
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
      titulo={regra ? 'Editar regra de comissão' : 'Nova regra de comissão'}
      descricao={produto.nome}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {regra ? 'Salvar alterações' : 'Cadastrar regra'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}
      <CampoTexto
        rotulo="Nome"
        placeholder="Ex.: Comissão da adesão"
        autoComplete="off"
        erro={errors.nome?.message}
        {...register('nome', {
          validate: (v) => v.trim() !== '' || 'Informe o nome.',
          maxLength: { value: 150, message: 'Use no máximo 150 caracteres.' },
        })}
      />
      {regra && congelada ? (
        <p className={estilos.nota}>
          Esta regra já gerou comissão ({descreverCalculo(regra)}, a partir de {formatarData(regra.vigenciaInicio)}),
          então o cálculo não muda mais. Para um novo cálculo, informe até quando esta vale e cadastre outra regra a
          partir do dia seguinte.
        </p>
      ) : (
        <>
          {bases.includes('MENSALIDADE') && (
            <CampoEscolha
              rotulo="Quando você recebe"
              opcoes={[
                { valor: 'FECHAMENTO', texto: 'Pela venda' },
                { valor: 'MENSAL', texto: 'Todo mês' },
              ]}
              {...register('frequencia')}
            />
          )}
          {mensal && (
            <p className={estilos.nota}>
              Gera uma comissão por mês sobre a mensalidade do contrato, enquanto ele estiver ativo.
            </p>
          )}
          <LinhaCampos>
            {!mensal && (
              <CampoSelecao rotulo="Calculada sobre" erro={errors.baseCalculo?.message} {...register('baseCalculo')}>
                {bases.map((b) => (
                  <option key={b} value={b}>
                    {BASE_CALCULO[b]}
                  </option>
                ))}
              </CampoSelecao>
            )}
            <CampoSelecao rotulo="Quanto você recebe" erro={errors.tipoCalculo?.message} {...register('tipoCalculo')}>
              {(Object.keys(TIPO_CALCULO) as TipoCalculoComissao[]).map((t) => (
                <option key={t} value={t}>
                  {TIPO_CALCULO[t]}
                </option>
              ))}
            </CampoSelecao>
          </LinhaCampos>
          <LinhaCampos>
            {tipo === 'PERCENTUAL' && (
              <CampoTexto
                key="percentual"
                rotulo="Percentual"
                prefixo="%"
                inputMode="decimal"
                autoComplete="off"
                placeholder="10"
                erro={errors.percentual?.message}
                {...register('percentual', { validate: validarPercentual })}
              />
            )}
            {tipo === 'VALOR_FIXO' && (
              <CampoMoeda
                key="valorFixo"
                rotulo="Valor da comissão"
                erro={errors.valorFixo?.message}
                {...register('valorFixo', { validate: validarValorFixo })}
              />
            )}
            {!mensal && (
              <CampoTexto
                rotulo="Parcelas"
                inputMode="numeric"
                autoComplete="off"
                dica="Em quantas vezes você recebe."
                erro={errors.quantidadeParcelas?.message}
                {...register('quantidadeParcelas', { validate: validarParcelas })}
              />
            )}
          </LinhaCampos>
        </>
      )}
      <LinhaCampos>
        {!congelada && (
          <CampoTexto
            rotulo="Vale a partir de"
            type="date"
            dica="Vendas com data anterior não usam esta regra."
            erro={errors.vigenciaInicio?.message}
            {...register('vigenciaInicio', { validate: (v) => ehData(v) || 'Informe a data.' })}
          />
        )}
        <CampoTexto
          rotulo="Vale até"
          type="date"
          opcional
          dica="Em branco, vale sem data para acabar."
          erro={errors.vigenciaFim?.message}
          {...register('vigenciaFim', {
            validate: (v) => !v || v >= getValues('vigenciaInicio') || 'O fim não pode ser anterior ao início.',
          })}
        />
      </LinhaCampos>
      <CampoAreaTexto
        rotulo="Descrição"
        opcional
        erro={errors.descricao?.message}
        {...register('descricao', { maxLength: { value: 5000, message: 'Use no máximo 5.000 caracteres.' } })}
      />
    </Painel>
  )
}
