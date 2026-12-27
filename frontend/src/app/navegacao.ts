import type { NomeIcone } from './Icone'

export interface ItemNavegacao {
  texto: string
  para: string
  icone: NomeIcone
  /** Tela prevista em etapa posterior: aparece desabilitada. */
  emBreve?: boolean
}

export interface GrupoNavegacao {
  titulo?: string
  itens: ItemNavegacao[]
}

export const NAVEGACAO: GrupoNavegacao[] = [
  { itens: [{ texto: 'Visão geral', para: '/', icone: 'visao' }] },
  {
    titulo: 'Comercial',
    itens: [
      { texto: 'Negociações', para: '/negociacoes', icone: 'negociacoes' },
      { texto: 'Vendas', para: '/vendas', icone: 'vendas' },
    ],
  },
  {
    titulo: 'Recorrência',
    itens: [{ texto: 'Contratos', para: '/contratos', icone: 'contratos' }],
  },
  {
    titulo: 'Financeiro',
    itens: [{ texto: 'Comissões a receber', para: '/comissoes', icone: 'comissoes' }],
  },
  {
    titulo: 'Cadastros',
    itens: [
      { texto: 'Clientes', para: '/clientes', icone: 'clientes' },
      { texto: 'Produtos e categorias', para: '/produtos', icone: 'produtos' },
    ],
  },
]
