import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { NavLink, Outlet, ScrollRestoration } from 'react-router'
import { catalogoApi } from '../api/catalogo'
import { AvisosProvider } from '../components/Avisos'
import estilos from './AppShell.module.css'
import { Icone } from './Icone'
import { NAVEGACAO } from './navegacao'

function Marca() {
  return (
    <span className={estilos.marca}>
      <span className={estilos.marcaGlifo} aria-hidden="true">
        <span />
        <span />
        <span />
      </span>
      <span className={estilos.marcaTexto}>Recurring Genx</span>
    </span>
  )
}

/** Indicador discreto de conexão com a API local (consulta leve a /categorias). */
function EstadoApi() {
  const { isError, isPending } = useQuery({
    queryKey: ['saude-api'],
    queryFn: ({ signal }) => catalogoApi.categorias(signal),
    refetchInterval: 30_000,
    retry: false,
  })
  const estado = isPending ? 'verificando' : isError ? 'fora' : 'ok'
  const texto = { verificando: 'Verificando API…', fora: 'API sem resposta', ok: 'API local conectada' }[estado]
  return (
    <p className={estilos.api} data-estado={estado} title={texto}>
      <span className={estilos.apiPonto} aria-hidden="true" />
      <span className={estilos.apiTexto}>{texto}</span>
    </p>
  )
}

export function AppShell() {
  const [menuAberto, setMenuAberto] = useState(false)

  return (
    <AvisosProvider>
      <a href="#conteudo" className={estilos.pular}>
        Pular para o conteúdo
      </a>
      <div className={estilos.estrutura}>
        <header className={estilos.barraMovel}>
          <button
            type="button"
            className={estilos.botaoMenu}
            aria-expanded={menuAberto}
            aria-controls="navegacao-principal"
            onClick={() => setMenuAberto((aberto) => !aberto)}
          >
            <Icone nome="menu" />
            <span className="visualmente-oculto">Menu</span>
          </button>
          <Marca />
        </header>

        <aside id="navegacao-principal" className={estilos.lateral} data-aberto={menuAberto || undefined}>
          <div className={estilos.lateralTopo}>
            <Marca />
          </div>
          <nav aria-label="Principal" className={estilos.nav}>
            {NAVEGACAO.map((grupo, indice) => (
              <div key={grupo.titulo ?? indice} className={estilos.grupo}>
                {grupo.titulo && <p className={estilos.grupoTitulo}>{grupo.titulo}</p>}
                <ul>
                  {grupo.itens.map((item) => (
                    <li key={item.para}>
                      {item.emBreve ? (
                        <span className={estilos.item} aria-disabled="true" title={`${item.texto}: em breve`}>
                          <Icone nome={item.icone} />
                          <span className={estilos.itemTexto}>{item.texto}</span>
                          <span className={estilos.emBreve}>em breve</span>
                        </span>
                      ) : (
                        <NavLink
                          to={item.para}
                          end={item.para === '/'}
                          className={estilos.item}
                          title={item.texto}
                          onClick={() => setMenuAberto(false)}
                        >
                          <Icone nome={item.icone} />
                          <span className={estilos.itemTexto}>{item.texto}</span>
                        </NavLink>
                      )}
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </nav>
          <EstadoApi />
        </aside>

        {menuAberto && <div className={estilos.veu} onClick={() => setMenuAberto(false)} aria-hidden="true" />}

        <main id="conteudo" className={estilos.conteudo} tabIndex={-1}>
          <div className={estilos.coluna}>
            <Outlet />
          </div>
        </main>
      </div>
      <ScrollRestoration />
    </AvisosProvider>
  )
}
