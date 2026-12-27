import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import type { ModeloCobranca, Produto } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoAreaTexto, CampoEscolha, CampoMoeda, CampoSelecao, CampoTexto, LinhaCampos } from '../../components/Campos'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { aplicarErrosDoServidor } from '../../lib/errosFormulario'
import { lerMoeda, moedaParaCampo, textoOpcional } from '../../lib/format'
import { MODELO_COBRANCA } from '../../lib/labels'
import { useCategorias, useSalvarProduto, useTodosProdutos } from './hooks'

type CampoPreco = 'precoPadraoUnico' | 'precoPadraoAdesao' | 'precoPadraoMensalidade'

/** Preços aceitos em cada modelo; o banco recusa os demais. */
const PRECOS_DO_MODELO: Record<ModeloCobranca, { campo: CampoPreco; rotulo: string }[]> = {
  UNICA: [{ campo: 'precoPadraoUnico', rotulo: 'Preço padrão' }],
  RECORRENTE: [{ campo: 'precoPadraoMensalidade', rotulo: 'Mensalidade padrão' }],
  INICIAL_RECORRENTE: [
    { campo: 'precoPadraoAdesao', rotulo: 'Adesão padrão' },
    { campo: 'precoPadraoMensalidade', rotulo: 'Mensalidade padrão' },
  ],
}

interface Valores extends Record<CampoPreco, string> {
  nome: string
  descricao: string
  categoriaId: string
  produtoPaiId: string
  modeloCobranca: ModeloCobranca
}

const CAMPOS = [
  'nome',
  'descricao',
  'categoriaId',
  'produtoPaiId',
  'modeloCobranca',
  'precoPadraoUnico',
  'precoPadraoAdesao',
  'precoPadraoMensalidade',
] as const

const validarPreco = (texto: string) =>
  !Number.isNaN(lerMoeda(texto)) || 'Use um valor como 1.500,00 (até duas casas decimais).'

interface Props {
  aoFechar: () => void
  /** Ausente: cadastro novo. */
  produto?: Produto
  /** Categoria já escolhida no cadastro novo. */
  categoriaId?: number
  aoSalvar?: (produto: Produto) => void
}

/** Cadastro e edição de produto. Montado só enquanto aberto: cada abertura começa limpa. */
export function PainelProduto({ aoFechar, produto, categoriaId, aoSalvar }: Props) {
  const { avisar } = useAvisos()
  const salvar = useSalvarProduto()
  const categorias = useCategorias()
  const produtos = useTodosProdutos()
  const [camposDoServidor, setCamposDoServidor] = useState<string[]>([])
  const {
    register,
    handleSubmit,
    setError,
    control,
    formState: { errors },
  } = useForm<Valores>({
    defaultValues: {
      nome: produto?.nome ?? '',
      descricao: produto?.descricao ?? '',
      categoriaId: String(produto?.categoriaId ?? categoriaId ?? ''),
      produtoPaiId: String(produto?.produtoPaiId ?? ''),
      modeloCobranca: produto?.modeloCobranca ?? 'UNICA',
      precoPadraoUnico: moedaParaCampo(produto?.precoPadraoUnico),
      precoPadraoAdesao: moedaParaCampo(produto?.precoPadraoAdesao),
      precoPadraoMensalidade: moedaParaCampo(produto?.precoPadraoMensalidade),
    },
  })

  // valor explícito nos selects: as opções podem chegar depois do formulário
  const [categoriaEscolhida, paiEscolhido, modelo] = useWatch({
    control,
    name: ['categoriaId', 'produtoPaiId', 'modeloCobranca'],
  })
  const precos = PRECOS_DO_MODELO[modelo]

  // itens inativados continuam aqui só se já eram os deste produto
  const opcoesCategoria = (categorias.data ?? []).filter((c) => c.ativo || c.id === produto?.categoriaId)
  const categoriaForaDaLista = !!produto && !opcoesCategoria.some((c) => c.id === produto.categoriaId)
  const opcoesPai = (produtos.data ?? []).filter(
    (p) => p.id !== produto?.id && (p.ativo || p.id === produto?.produtoPaiId),
  )
  const paiForaDaLista = !!produto?.produtoPaiId && !opcoesPai.some((p) => p.id === produto.produtoPaiId)

  const enviar = handleSubmit((v) => {
    setCamposDoServidor([])
    const preco = (campo: CampoPreco) => (precos.some((p) => p.campo === campo) ? lerMoeda(v[campo]) : null)
    salvar.mutate(
      {
        id: produto?.id,
        dados: {
          nome: v.nome.trim(),
          descricao: textoOpcional(v.descricao),
          categoriaId: Number(v.categoriaId),
          produtoPaiId: Number(v.produtoPaiId) || null,
          modeloCobranca: v.modeloCobranca,
          precoPadraoUnico: preco('precoPadraoUnico'),
          precoPadraoAdesao: preco('precoPadraoAdesao'),
          precoPadraoMensalidade: preco('precoPadraoMensalidade'),
        },
      },
      {
        onSuccess: (salvo) => {
          avisar(produto ? 'Produto atualizado' : 'Produto cadastrado')
          aoFechar()
          aoSalvar?.(salvo)
        },
        onError: (erro) => setCamposDoServidor(aplicarErrosDoServidor(erro, setError, CAMPOS)),
      },
    )
  })

  const erroOpcoes = categorias.error ?? produtos.error

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo={produto ? 'Editar produto' : 'Novo produto'}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={salvar.isPending}>
            {produto ? 'Salvar alterações' : 'Cadastrar produto'}
          </Botao>
        </>
      }
    >
      {salvar.isError && <AlertaProblema erro={salvar.error} camposExibidos={camposDoServidor} />}
      {erroOpcoes && <AlertaProblema erro={erroOpcoes} titulo="Não foi possível carregar as opções" />}
      <CampoTexto
        rotulo="Nome"
        autoComplete="off"
        erro={errors.nome?.message}
        {...register('nome', {
          validate: (v) => v.trim() !== '' || 'Informe o nome.',
          maxLength: { value: 150, message: 'Use no máximo 150 caracteres.' },
        })}
      />
      <CampoSelecao
        rotulo="Categoria"
        erro={errors.categoriaId?.message}
        {...register('categoriaId', { validate: (v) => v !== '' || 'Escolha a categoria.' })}
        value={categoriaEscolhida}
      >
        <option value="">Escolha a categoria</option>
        {categoriaForaDaLista && <option value={produto.categoriaId}>{produto.categoriaNome}</option>}
        {opcoesCategoria.map((c) => (
          <option key={c.id} value={c.id}>
            {c.nome}
          </option>
        ))}
      </CampoSelecao>
      <CampoEscolha
        rotulo="Modelo de cobrança"
        erro={errors.modeloCobranca?.message}
        opcoes={(Object.keys(MODELO_COBRANCA) as ModeloCobranca[]).map((valor) => ({
          valor,
          texto: MODELO_COBRANCA[valor],
        }))}
        {...register('modeloCobranca')}
      />
      <LinhaCampos>
        {precos.map(({ campo, rotulo }) => (
          <CampoMoeda
            key={campo}
            rotulo={rotulo}
            opcional
            dica="Sugerido ao registrar uma venda."
            erro={errors[campo]?.message}
            {...register(campo, { validate: validarPreco })}
          />
        ))}
      </LinhaCampos>
      <CampoSelecao
        rotulo="Faz parte de"
        opcional
        dica="Use para módulos ou complementos de outro produto."
        erro={errors.produtoPaiId?.message}
        {...register('produtoPaiId')}
        value={paiEscolhido}
      >
        <option value="">Nenhum produto</option>
        {paiForaDaLista && <option value={produto.produtoPaiId!}>{produto.produtoPaiNome}</option>}
        {opcoesPai.map((p) => (
          <option key={p.id} value={p.id}>
            {p.nome}
          </option>
        ))}
      </CampoSelecao>
      <CampoAreaTexto
        rotulo="Descrição"
        opcional
        erro={errors.descricao?.message}
        {...register('descricao', { maxLength: { value: 5000, message: 'Use no máximo 5.000 caracteres.' } })}
      />
    </Painel>
  )
}
