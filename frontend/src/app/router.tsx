import { createBrowserRouter } from 'react-router'
import { ClienteDetalhePage } from '../features/clientes/ClienteDetalhePage'
import { ClientesPage } from '../features/clientes/ClientesPage'
import { ComissoesPage } from '../features/comissoes/ComissoesPage'
import { ContratoDetalhePage } from '../features/contratos/ContratoDetalhePage'
import { ContratosPage } from '../features/contratos/ContratosPage'
import { NegociacaoDetalhePage } from '../features/negociacoes/NegociacaoDetalhePage'
import { NegociacoesPage } from '../features/negociacoes/NegociacoesPage'
import { ProdutoDetalhePage } from '../features/produtos/ProdutoDetalhePage'
import { ProdutosPage } from '../features/produtos/ProdutosPage'
import { VendaDetalhePage } from '../features/vendas/VendaDetalhePage'
import { VendasPage } from '../features/vendas/VendasPage'
import { VisaoGeralPage } from '../features/visao-geral/VisaoGeralPage'
import { AppShell } from './AppShell'
import { ErroRota, PaginaNaoEncontrada } from './ErroRota'

export const rotas = [
  {
    path: '/',
    element: <AppShell />,
    errorElement: <ErroRota />,
    children: [
      { index: true, element: <VisaoGeralPage /> },
      { path: 'negociacoes', element: <NegociacoesPage /> },
      { path: 'negociacoes/:id', element: <NegociacaoDetalhePage /> },
      { path: 'vendas', element: <VendasPage /> },
      { path: 'vendas/:id', element: <VendaDetalhePage /> },
      { path: 'contratos', element: <ContratosPage /> },
      { path: 'contratos/:id', element: <ContratoDetalhePage /> },
      { path: 'comissoes', element: <ComissoesPage /> },
      { path: 'clientes', element: <ClientesPage /> },
      { path: 'clientes/:id', element: <ClienteDetalhePage /> },
      { path: 'produtos', element: <ProdutosPage /> },
      { path: 'produtos/:id', element: <ProdutoDetalhePage /> },
      { path: '*', element: <PaginaNaoEncontrada /> },
    ],
  },
]

export const router = createBrowserRouter(rotas)
