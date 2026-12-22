import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import type { Produto, Venda } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoMoeda, CampoSelecao, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { lerMoeda, moedaParaCampo, textoOpcional } from '../../lib/format'
import { MODELO_COBRANCA } from '../../lib/labels'
import { useAtrasado } from '../../lib/useAtrasado'
import { useClientes } from '../clientes/hooks'
import { useNegociacoesDoCliente, useProdutos, useSalvarVenda } from './hooks'

interface Valores {
  clienteId: string
  produtoId: string
  negociacaoId: string
  valorUnico: string
  valorAdesao: string
  valorMensalidade: string
  observacao: string
}

const CAMPOS = [
  'clienteId',
  'produtoId',
  'negociacaoId',
  'valorUnico',
  'valorAdesao',
  'valorMensalidade',
  'observacao',
] as const

function iniciais(venda?: Venda, clienteId?: number): Valores {
  return {
    clienteId: String(venda?.clienteId ?? clienteId ?? ''),
    produtoId: venda ? String(venda.produtoId) : '',
    negociacaoId: venda?.negociacaoId ? String(venda.negociacaoId) : '',
    valorUnico: moedaParaCampo(venda?.valorUnico),
    valorAdesao: moedaParaCampo(venda?.valorAdesao),
    valorMensalidade: moedaParaCampo(venda?.valorMensalidade),
    observacao: venda?.observacao ?? '',
  }
}

const validarMoeda = (texto: string) => {
  const valor = lerMoeda(texto)
  if (valor === null) return true
  return !Number.isNaN(valor) || 'Use um valor como 1.500,00 (até duas casas decimais).'
}

/** Orientação sobre os valores esperados pelo modelo de cobrança do produto. */
function dicaModelo(produto: Produto | undefined): string | undefined {
  if (!produto) return undefined
  const textos: Record<Produto['modeloCobranca'], string> = {
    UNICA: 'normalmente usa o valor único.',
    RECORRENTE: 'normalmente usa a mensalidade.',
    INICIAL_RECORRENTE: 'normalmente usa adesão e mensalidade.',
  }
  return `${MODELO_COBRANCA[produto.modeloCobranca]}: ${textos[produto.modeloCobranca]}`
}

interface Props {
  aoFechar: () => void
  /** Ausente: venda nova. */
  venda?: Venda
  /** Cliente pré-selecionado (venda criada a partir do cliente). */
  cliente?: { id: number; nome: string }
  aoSalvar?: (venda: Venda) => void
}

/** Cadastro e edição de venda. Montado só enquanto aberto: cada abertura começa limpa. */
export function PainelVenda({ aoFechar, venda, cliente, aoSalvar }: Props) {
  const { avisar } = useAvisos()
  const salvar = useSalvarVenda()
  const produtos = useProdutos()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const [buscaCliente, setBuscaCliente] = useState('')
  const buscaAtrasada = useAtrasado(buscaCliente.trim())
  const clienteFixo = venda ? { id: venda.clienteId, nome: venda.clienteNome } : cliente

  const {
    register,
    handleSubmit,
    setError,
    setValue,
    getValues,
    control,
    formState: { errors },
  } = useForm<Valores>({ defaultValues: iniciais(venda, cliente?.id) })

  const clienteId = Number(useWatch({ control, name: 'clienteId' })) || undefined
  const produtoId = Number(useWatch({ control, name: 'produtoId' })) || undefined
  const produtoSelecionado = produtos.data?.find((p) => p.id === produtoId)

  const clientes = useClientes({ nome: buscaAtrasada || undefined, tamanho: 50 })
  const negociacoes = useNegociacoesDoCliente(clienteId)

  // ao escolher um produto, sugere os preços padrão nos campos ainda vazios
  function aoEscolherProduto(id: number) {
    const produto = produtos.data?.find((p) => p.id === id)
    if (!produto) return
    const sugestoes = [
      ['valorUnico', produto.precoPadraoUnico],
      ['valorAdesao', produto.precoPadraoAdesao],
      ['valorMensalidade', produto.precoPadraoMensalidade],
    ] as const
    for (const [campo, preco] of sugestoes) {
      if (preco !== null && getValues(campo).trim() === '') setValue(campo, moedaParaCampo(preco))
    }
  }

  const produtosDisponiveis = (produtos.data ?? []).filter((p) => p.ativo || p.id === venda?.produtoId)
  const listaClientes = clientes.data?.conteudo.filter((c) => c.ativo) ?? []

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    salvar.mutate(
      {
        id: venda?.id,
        dados: {
          clienteId: Number(v.clienteId),
          produtoId: Number(v.produtoId),
          negociacaoId: v.negociacaoId ? Number(v.negociacaoId) : null,
          valorUnico: lerMoeda(v.valorUnico),
          valorAdesao: lerMoeda(v.valorAdesao),
          valorMensalidade: lerMoeda(v.valorMensalidade),
          observacao: textoOpcional(v.observacao),
        },
      },
      {
        onSuccess: (salva) => {
          avisar(venda ? 'Venda atualizada' : 'Venda registrada')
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
      titulo={venda ? `Editar venda #${venda.id}` : 'Nova venda'}
      descricao={venda ? 'Os dados comerciais só podem mudar enquanto a venda está em negociação.' : undefined}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {venda ? 'Salvar alterações' : 'Registrar venda'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}

      {clienteFixo ? (
        <CampoTexto rotulo="Cliente" value={clienteFixo.nome} readOnly disabled />
      ) : (
        <>
          <CampoTexto
            rotulo="Buscar cliente"
            type="search"
            value={buscaCliente}
            onChange={(e) => setBuscaCliente(e.target.value)}
            placeholder="Digite parte do nome"
          />
          <CampoSelecao
            rotulo="Cliente"
            erro={errors.clienteId?.message}
            dica={clientes.isError ? 'Não foi possível carregar os clientes.' : 'Somente clientes ativos.'}
            {...register('clienteId', {
              required: 'Escolha o cliente.',
              onChange: () => setValue('negociacaoId', ''),
            })}
          >
            <option value="">
              {clientes.isPending ? 'Carregando…' : listaClientes.length ? 'Escolha um cliente' : 'Nenhum cliente encontrado'}
            </option>
            {listaClientes.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
                {c.documento ? ` (${c.documento})` : ''}
              </option>
            ))}
          </CampoSelecao>
        </>
      )}

      <CampoSelecao
        rotulo="Produto"
        erro={errors.produtoId?.message}
        dica={produtos.isError ? 'Não foi possível carregar os produtos.' : dicaModelo(produtoSelecionado)}
        {...register('produtoId', {
          required: 'Escolha o produto.',
          onChange: (e) => aoEscolherProduto(Number(e.target.value)),
        })}
      >
        <option value="">
          {produtos.isPending
            ? 'Carregando…'
            : produtosDisponiveis.length
              ? 'Escolha um produto'
              : 'Nenhum produto ativo no catálogo'}
        </option>
        {produtosDisponiveis.map((p) => (
          <option key={p.id} value={p.id}>
            {p.nome} ({p.categoriaNome})
          </option>
        ))}
      </CampoSelecao>

      <CampoSelecao
        rotulo="Negociação"
        opcional
        disabled={!clienteId}
        erro={errors.negociacaoId?.message}
        dica={!clienteId ? 'Escolha o cliente para ver as negociações dele.' : undefined}
        {...register('negociacaoId')}
      >
        <option value="">Sem negociação vinculada</option>
        {(negociacoes.data?.conteudo ?? []).map((n) => (
          <option key={n.id} value={n.id}>
            {n.titulo}
          </option>
        ))}
      </CampoSelecao>

      <LinhaCampos>
        <CampoMoeda
          rotulo="Valor único"
          opcional
          erro={errors.valorUnico?.message}
          {...register('valorUnico', { validate: validarMoeda })}
        />
        <CampoMoeda
          rotulo="Adesão"
          opcional
          erro={errors.valorAdesao?.message}
          {...register('valorAdesao', { validate: validarMoeda })}
        />
        <CampoMoeda
          rotulo="Mensalidade"
          opcional
          erro={errors.valorMensalidade?.message}
          {...register('valorMensalidade', { validate: validarMoeda })}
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
