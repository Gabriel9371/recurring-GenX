import { useState, type ReactNode } from 'react'
import type { Comissao, Contrato, ParcelaComissao, Venda } from '../../api/types'
import { Botao, BotaoLink } from '../../components/Botao'
import { formatarData, formatarMoeda, hojeISO } from '../../lib/format'
import { useComissoesMensais, useSituacoesParcelas } from './hooks'
import { RecebimentoDaParcela } from './RecebimentoDaParcela'
import estilos from './TrilhaVenda.module.css'

interface Pendencia {
  parcela: ParcelaComissao
  totalParcelas: number
  falta: number
}

interface Props {
  venda: Venda
  /** Null: a venda não gerou comissão pelo fechamento. */
  comissao: Comissao | null
  contrato: Contrato | null
  /** A venda passa por um contrato: ele já existe ou o produto rende comissão mensal. */
  temContrato: boolean
  aoFecharVenda: () => void
  aoCriarContrato: () => void
}

/** Em que etapa a venda está e o que fazer agora. Só para vendas em negociação ou fechadas. */
export function TrilhaVenda({ venda, comissao, contrato, temContrato, aoFecharVenda, aoCriarContrato }: Props) {
  const [recebendo, setRecebendo] = useState<Pendencia | null>(null)
  const parcelas = comissao?.status === 'ATIVA' ? comissao.parcelas : []
  const { situacoes, erro, carregando } = useSituacoesParcelas(parcelas)
  const mensais = useComissoesMensais(venda.id, !!contrato)

  const pendencias: Pendencia[] = [
    ...parcelas.map((p) => ({
      parcela: p,
      totalParcelas: parcelas.length,
      falta: situacoes[p.id]?.saldoRestante ?? 0,
    })),
    ...(mensais.data ?? [])
      .filter((m) => m.status === 'ATIVA')
      .map((m) => ({
        parcela: { id: m.parcelaId, numero: 1, valor: m.valor, dataPrevistaPagamento: m.dataPrevista },
        totalParcelas: 1,
        falta: m.valor - m.valorRecebido,
      })),
  ]
    .filter((p) => p.falta > 0)
    .sort((a, b) => (a.parcela.dataPrevistaPagamento ?? '').localeCompare(b.parcela.dataPrevistaPagamento ?? ''))
  const proxima = pendencias[0]

  const etapas = ['Negociação', 'Venda fechada', ...(temContrato ? ['Contrato ativo'] : []), 'Recebendo comissão']
  let atual = etapas.length - 1
  let titulo: string
  let texto: ReactNode
  let acao: ReactNode = null

  if (venda.status === 'EM_NEGOCIACAO') {
    atual = 0
    titulo = 'Próximo passo: fechar a venda'
    texto = 'Quando o cliente confirmar, feche a venda. Você vê quanto vai receber antes de confirmar.'
    acao = (
      <Botao variante="primario" onClick={aoFecharVenda}>
        Fechar venda
      </Botao>
    )
  } else if (temContrato && !contrato) {
    atual = 2
    titulo = 'Próximo passo: criar o contrato'
    texto = 'Você ganha uma comissão por mês com este produto. Ela começa a contar com o contrato.'
    acao = (
      <Botao variante="primario" onClick={aoCriarContrato}>
        Criar contrato
      </Botao>
    )
  } else if (contrato?.status === 'PENDENTE') {
    atual = 2
    titulo = 'Próximo passo: ativar o contrato'
    texto = 'O contrato foi criado, mas a comissão mensal só começa a contar depois da ativação.'
    acao = (
      <BotaoLink to={`/contratos/${contrato.id}`} variante="primario">
        Ir para a ativação
      </BotaoLink>
    )
  } else if (erro || mensais.isError) {
    titulo = 'Venda fechada'
    texto = 'Não foi possível carregar os recebimentos. Veja os detalhes abaixo.'
  } else if (carregando || (!!contrato && mensais.isPending)) {
    titulo = 'Venda fechada'
    texto = 'Carregando os recebimentos…'
  } else if (proxima) {
    const data = proxima.parcela.dataPrevistaPagamento
    const venceu = data !== null && data <= hojeISO()
    titulo = `${venceu ? 'Recebimento para confirmar' : 'Próximo recebimento'}: ${formatarMoeda(proxima.falta)}`
    texto = venceu
      ? `Estava previsto para ${formatarData(data)}. Se o dinheiro já caiu, registre aqui.`
      : data
        ? `Previsto para ${formatarData(data)}. Quando o dinheiro cair, registre aqui.`
        : 'Quando o dinheiro cair, registre aqui.'
    acao = (
      <Botao variante={venceu ? 'primario' : 'secundario'} onClick={() => setRecebendo(proxima)}>
        Já recebi
      </Botao>
    )
  } else if (contrato?.status === 'ATIVO') {
    titulo = 'Tudo recebido até agora'
    texto = 'Enquanto o contrato estiver ativo, a comissão de cada mês aparece aqui.'
  } else {
    atual = etapas.length
    titulo = 'Nada a receber no momento'
    texto =
      contrato?.status === 'SUSPENSO'
        ? 'O contrato está suspenso, então a comissão mensal está parada.'
        : 'Não há comissão em aberto nesta venda.'
  }

  return (
    <section className={estilos.trilha} aria-label="Andamento da venda">
      <ol className={estilos.etapas}>
        {etapas.map((etapa, i) => (
          <li
            key={etapa}
            className={estilos.etapa}
            data-estado={i < atual ? 'feita' : i === atual ? 'atual' : undefined}
            aria-current={i === atual ? 'step' : undefined}
          >
            <span>
              {etapa}
              {i < atual && <span className="visualmente-oculto"> (concluída)</span>}
            </span>
          </li>
        ))}
      </ol>
      <div className={estilos.proximo}>
        <div>
          <h2 className={estilos.titulo}>{titulo}</h2>
          <p className={estilos.texto}>{texto}</p>
        </div>
        {acao}
      </div>
      {recebendo && (
        <RecebimentoDaParcela
          parcela={recebendo.parcela}
          totalParcelas={recebendo.totalParcelas}
          aoFechar={() => setRecebendo(null)}
        />
      )}
    </section>
  )
}
