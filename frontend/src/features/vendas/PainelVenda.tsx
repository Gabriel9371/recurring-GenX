import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import type { Cliente, ModeloCobranca, Produto, Venda } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoMoeda, CampoSelecao, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { formatarDocumento } from '../../lib/documento'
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

type CampoValor = 'valorUnico' | 'valorAdesao' | 'valorMensalidade'

const VALORES: { campo: CampoValor; rotulo: string; preco: (p: Produto) => number | null }[] = [
  { campo: 'valorUnico', rotulo: 'Valor único', preco: (p) => p.precoPadraoUnico },
  { campo: 'valorAdesao', rotulo: 'Adesão', preco: (p) => p.precoPadraoAdesao },
  { campo: 'valorMensalidade', rotulo: 'Mensalidade', preco: (p) => p.precoPadraoMensalidade },
]

/** Valores aceitos em cada modelo; o banco recusa os demais. */
const VALORES_DO_MODELO: Record<ModeloCobranca, readonly CampoValor[]> = {
  UNICA: ['valorUnico'],
  RECORRENTE: ['valorMensalidade'],
  INICIAL_RECORRENTE: ['valorAdesao', 'valorMensalidade'],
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
  const [clienteMarcado, setClienteMarcado] = useState<Cliente>()
  const buscaAtrasada = useAtrasado(buscaCliente.trim())
  const clienteFixo = venda ? { id: venda.clienteId, nome: venda.clienteNome } : cliente

  const {
    register,
    handleSubmit,
    setError,
    setValue,
    getValues,
    clearErrors,
    control,
    formState: { errors },
  } = useForm<Valores>({ defaultValues: iniciais(venda, cliente?.id) })

  // Os selects recebem o valor do formulário explicitamente: as opções chegam
  // depois (ou mudam com a busca) e, sem isso, o navegador voltaria à opção vazia.
  const [clienteEscolhido, produtoEscolhido, negociacaoEscolhida] = useWatch({
    control,
    name: ['clienteId', 'produtoId', 'negociacaoId'],
  })
  const clienteId = Number(clienteEscolhido) || undefined
  const produtoId = Number(produtoEscolhido) || undefined
  const produtoSelecionado = produtos.data?.find((p) => p.id === produtoId)

  const clientes = useClientes({ busca: buscaAtrasada || undefined, tamanho: 50 })
  const negociacoes = useNegociacoesDoCliente(clienteId)

  /**
   * Ajusta os valores ao novo produto: limpa os que o modelo não usa e troca pelo
   * preço padrão os vazios ou ainda iguais à sugestão do produto anterior. Um
   * valor negociado (digitado) que o novo modelo também usa é mantido.
   */
  function aoEscolherProduto(id: number) {
    const produto = produtos.data?.find((p) => p.id === id)
    if (!produto) return
    const anterior = produtoSelecionado
    for (const { campo, preco } of VALORES) {
      if (!VALORES_DO_MODELO[produto.modeloCobranca].includes(campo)) {
        setValue(campo, '')
        clearErrors(campo)
        continue
      }
      const atual = getValues(campo).trim()
      const eraSugestao = !!anterior && preco(anterior) !== null && lerMoeda(atual) === preco(anterior)
      if (atual === '' || eraSugestao) setValue(campo, moedaParaCampo(preco(produto)))
    }
  }

  const produtosDisponiveis = (produtos.data ?? []).filter((p) => p.ativo)
  // a API só lista produtos ativos: o da venda pode ter sido inativado (ou a lista ainda não chegou)
  const produtoForaDaLista = !!venda && !produtosDisponiveis.some((p) => p.id === venda.produtoId)
  const camposValor = produtoSelecionado
    ? VALORES.filter((v) => VALORES_DO_MODELO[produtoSelecionado.modeloCobranca].includes(v.campo))
    : VALORES

  const encontrados = clientes.data?.conteudo.filter((c) => c.ativo) ?? []
  // o cliente escolhido continua na lista mesmo que uma nova busca não o traga
  const listaClientes =
    clienteMarcado && clienteMarcado.id === clienteId && !encontrados.some((c) => c.id === clienteMarcado.id)
      ? [clienteMarcado, ...encontrados]
      : encontrados

  const listaNegociacoes = negociacoes.data?.conteudo ?? []
  const negociacaoForaDaLista =
    negociacaoEscolhida !== '' && !listaNegociacoes.some((n) => String(n.id) === negociacaoEscolhida)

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
            placeholder="Nome ou CPF/CNPJ"
          />
          <CampoSelecao
            rotulo="Cliente"
            erro={errors.clienteId?.message}
            dica={clientes.isError ? 'Não foi possível carregar os clientes.' : 'Somente clientes ativos.'}
            {...register('clienteId', {
              required: 'Escolha o cliente.',
              onChange: (e) => {
                setClienteMarcado(listaClientes.find((c) => c.id === Number(e.target.value)))
                setValue('negociacaoId', '')
              },
            })}
            value={clienteEscolhido}
          >
            <option value="">
              {clientes.isPending ? 'Carregando…' : listaClientes.length ? 'Escolha um cliente' : 'Nenhum cliente encontrado'}
            </option>
            {listaClientes.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
                {c.documento ? ` (${formatarDocumento(c.documento)})` : ''}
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
        value={produtoEscolhido}
      >
        <option value="">
          {produtos.isPending
            ? 'Carregando…'
            : produtosDisponiveis.length
              ? 'Escolha um produto'
              : 'Cadastre um produto em Produtos e categorias'}
        </option>
        {produtoForaDaLista && <option value={venda.produtoId}>{venda.produtoNome}</option>}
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
        value={negociacaoEscolhida}
      >
        <option value="">Sem negociação vinculada</option>
        {negociacaoForaDaLista && <option value={negociacaoEscolhida}>Negociação #{negociacaoEscolhida}</option>}
        {listaNegociacoes.map((n) => (
          <option key={n.id} value={n.id}>
            {n.titulo}
          </option>
        ))}
      </CampoSelecao>

      <LinhaCampos>
        {camposValor.map(({ campo, rotulo }) => (
          <CampoMoeda
            key={campo}
            rotulo={rotulo}
            opcional
            erro={errors[campo]?.message}
            {...register(campo, { validate: validarMoeda })}
          />
        ))}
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
