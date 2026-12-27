import type { PesquisaClientes } from './clientes'
import type { PesquisaContratos, PesquisaHistorico } from './contratos'
import type { PesquisaParcelas } from './financeiro'
import type { PesquisaNegociacoes } from './negociacoes'
import type { ParcelaFiltro } from './types'
import type { PesquisaVendas } from './vendas'

/** Chaves do TanStack Query, agrupadas por recurso para invalidação. */
export const chaves = {
  clientes: {
    todos: ['clientes'] as const,
    lista: (p: PesquisaClientes) => ['clientes', 'lista', p] as const,
    detalhe: (id: number) => ['clientes', 'detalhe', id] as const,
  },
  catalogo: {
    todos: ['catalogo'] as const,
    /** Só os ativos. */
    produtos: ['catalogo', 'produtos'] as const,
    todosProdutos: ['catalogo', 'todos-produtos'] as const,
    produto: (id: number) => ['catalogo', 'produto', id] as const,
    regras: (produtoId: number) => ['catalogo', 'regras', produtoId] as const,
    categorias: ['catalogo', 'categorias'] as const,
    regraVigente: (produtoId: number, data: string) => ['catalogo', 'regra-vigente', produtoId, data] as const,
  },
  negociacoes: {
    todas: ['negociacoes'] as const,
    lista: (p: PesquisaNegociacoes) => ['negociacoes', 'lista', p] as const,
    detalhe: (id: number) => ['negociacoes', 'detalhe', id] as const,
  },
  vendas: {
    todas: ['vendas'] as const,
    lista: (p: PesquisaVendas) => ['vendas', 'lista', p] as const,
    detalhe: (id: number) => ['vendas', 'detalhe', id] as const,
    /** Fica sob 'vendas' para recarregar junto com qualquer mudança em uma venda. */
    daNegociacao: (negociacaoId: number) => ['vendas', 'negociacao', negociacaoId] as const,
    comissao: (id: number) => ['vendas', 'comissao', id] as const,
    contrato: (id: number) => ['vendas', 'contrato', id] as const,
  },
  contratos: {
    todos: ['contratos'] as const,
    lista: (p: PesquisaContratos) => ['contratos', 'lista', p] as const,
    detalhe: (id: number) => ['contratos', 'detalhe', id] as const,
    recorrencia: ['contratos', 'recorrencia'] as const,
    renovacoes: (id: number) => ['contratos', 'renovacoes', id] as const,
    historico: (id: number, p: PesquisaHistorico) => ['contratos', 'historico', id, p] as const,
  },
  financeiro: {
    todos: ['financeiro'] as const,
    /** Sob 'financeiro' para recarregar a cada recebimento ou estorno. */
    mensais: (vendaId: number) => ['financeiro', 'mensais', vendaId] as const,
    parcelas: (p: PesquisaParcelas) => ['financeiro', 'parcelas', p] as const,
    totais: (f: ParcelaFiltro) => ['financeiro', 'totais', f] as const,
    resumo: ['financeiro', 'resumo'] as const,
    situacao: (parcelaId: number) => ['financeiro', 'situacao', parcelaId] as const,
    recebimentos: (comissaoId: number) => ['financeiro', 'recebimentos', comissaoId] as const,
    estornos: (recebimentoId: number) => ['financeiro', 'estornos', recebimentoId] as const,
  },
}
