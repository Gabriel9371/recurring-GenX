import type { ReactNode } from 'react'
import { BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando } from '../../components/Estados'
import { Secao } from '../../components/Secao'
import { formatarMoeda, hojeISO, pluralizar, somarDias } from '../../lib/format'
import { useResumoFinanceiro } from '../comissoes/hooks'
import { useContratos } from '../contratos/hooks'
import estilos from './VisaoGeral.module.css'

const DIAS_PARA_RENOVAR = 30

interface Item {
  tom: 'rosa' | 'pessego'
  titulo: string
  texto: ReactNode
  para: string
  botao: string
}

/** Pendências que dependem de uma ação do usuário, da mais urgente para a menos. */
export function Atencao() {
  const limite = somarDias(hojeISO(), DIAS_PARA_RENOVAR)
  const resumo = useResumoFinanceiro()
  const pendentes = useContratos({ status: 'PENDENTE', tamanho: 1 })
  const terminando = useContratos({ status: 'ATIVO', dataFimAte: limite, tamanho: 1 })
  const consultas = [resumo, pendentes, terminando]
  const erro = consultas.find((c) => c.isError)?.error

  const itens: Item[] = []
  if (resumo.data && resumo.data.parcelasAtrasadas > 0) {
    itens.push({
      tom: 'rosa',
      titulo: pluralizar(resumo.data.parcelasAtrasadas, 'comissão atrasada', 'comissões atrasadas'),
      texto: `Somam ${formatarMoeda(resumo.data.valorAtrasado)}. Registre o que já caiu na conta ou cobre o pagamento.`,
      para: '/comissoes?situacao=ATRASADA',
      botao: 'Ver atrasadas',
    })
  }
  if (pendentes.data && pendentes.data.totalElementos > 0) {
    const [unico] = pendentes.data.conteudo
    const total = pendentes.data.totalElementos
    itens.push({
      tom: 'pessego',
      titulo: pluralizar(total, 'contrato para ativar', 'contratos para ativar'),
      texto:
        total === 1
          ? `${unico.produtoNome}, de ${unico.clienteNome}. A comissão mensal só conta depois da ativação.`
          : 'A comissão mensal só conta depois da ativação.',
      para: total === 1 ? `/contratos/${unico.id}` : '/contratos?status=PENDENTE',
      botao: total === 1 ? 'Abrir contrato' : 'Ver contratos',
    })
  }
  if (terminando.data && terminando.data.totalElementos > 0) {
    const [unico] = terminando.data.conteudo
    const total = terminando.data.totalElementos
    itens.push({
      tom: 'pessego',
      titulo: pluralizar(total, 'contrato para renovar', 'contratos para renovar'),
      texto:
        total === 1
          ? `${unico.produtoNome}, de ${unico.clienteNome}.`
          : `Já terminaram ou terminam nos próximos ${DIAS_PARA_RENOVAR} dias.`,
      para: total === 1 ? `/contratos/${unico.id}` : `/contratos?status=ATIVO&terminaAte=${limite}`,
      botao: total === 1 ? 'Abrir contrato' : 'Ver contratos',
    })
  }

  return (
    <Secao titulo="O que precisa da sua atenção">
      {erro && (
        <AlertaProblema
          erro={erro}
          aoTentarNovamente={() => consultas.forEach((c) => c.isError && void c.refetch())}
        />
      )}
      {itens.length > 0 ? (
        <ul className={estilos.atencao}>
          {itens.map((item) => (
            <li key={item.titulo} data-tom={item.tom}>
              <div>
                <p className={estilos.atencaoTitulo}>{item.titulo}</p>
                <p className={estilos.nota}>{item.texto}</p>
              </div>
              <BotaoLink to={item.para}>{item.botao}</BotaoLink>
            </li>
          ))}
        </ul>
      ) : erro ? null : consultas.some((c) => c.isPending) ? (
        <Carregando />
      ) : (
        <p className={estilos.emDia}>Tudo em dia. Nenhuma comissão atrasada e nenhum contrato pendente.</p>
      )}
    </Secao>
  )
}
