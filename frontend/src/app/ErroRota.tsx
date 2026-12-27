import { isRouteErrorResponse, useRouteError } from 'react-router'
import { BotaoLink } from '../components/Botao'
import { EstadoVazio } from '../components/Estados'
import { PageHeader } from '../components/PageHeader'

export function ErroRota() {
  const erro = useRouteError()
  const naoEncontrada = isRouteErrorResponse(erro) && erro.status === 404
  return (
    <>
      <PageHeader titulo={naoEncontrada ? 'Página não encontrada' : 'Algo saiu do lugar'} />
      <EstadoVazio
        titulo={naoEncontrada ? 'Este endereço não existe.' : 'A tela não pôde ser exibida.'}
        acao={<BotaoLink to="/">Ir para a visão geral</BotaoLink>}
      >
        {!naoEncontrada && erro instanceof Error && <p>{erro.message}</p>}
      </EstadoVazio>
    </>
  )
}

export function PaginaNaoEncontrada() {
  return (
    <>
      <PageHeader titulo="Página não encontrada" />
      <EstadoVazio titulo="Este endereço não existe." acao={<BotaoLink to="/">Ir para a visão geral</BotaoLink>} />
    </>
  )
}
