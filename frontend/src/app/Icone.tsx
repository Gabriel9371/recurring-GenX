export type NomeIcone = 'visao' | 'negociacoes' | 'vendas' | 'contratos' | 'comissoes' | 'clientes' | 'produtos' | 'menu'

const CAMINHOS: Record<NomeIcone, string> = {
  // três células da régua
  visao: 'M3 9h4v6H3zM10 9h4v6h-4zM17 9h4v6h-4z',
  negociacoes: 'M4 6h16M4 12h10M4 18h6',
  vendas: 'M4 18l5-6 4 3 7-9M15 6h5v5',
  contratos: 'M7 3h7l4 4v14H7zM14 3v4h4M10 12h5M10 16h5',
  comissoes: 'M3 6h18v12H3zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM6 12h.01M18 12h.01',
  clientes: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21c1-4 4-6 8-6s7 2 8 6',
  produtos: 'M4 7l8-4 8 4v10l-8 4-8-4zM4 7l8 4 8-4M12 11v10',
  menu: 'M4 7h16M4 12h16M4 17h16',
}

export function Icone({ nome }: { nome: NomeIcone }) {
  return (
    <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" focusable="false">
      <path
        d={CAMINHOS[nome]}
        fill="none"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}
