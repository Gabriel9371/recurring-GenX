import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import type { Comissao, ParcelaComissao, SituacaoParcela, Venda } from '../../api/types'
import { Botao, BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { MenuAcoes, type ItemMenu } from '../../components/MenuAcoes'
import { PageHeader } from '../../components/PageHeader'
import { ReguaParcelas } from '../../components/regua/ReguaParcelas'
import { ListaDados, Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarDataHora, formatarMoeda, TRACO } from '../../lib/format'
import { SITUACAO_PARCELA, STATUS_COMISSAO, STATUS_CONTRATO, STATUS_VENDA } from '../../lib/labels'
import { PainelContrato } from '../contratos/PainelContrato'
import { LinkNegociacao } from '../negociacoes/LinkNegociacao'
import { descreverCalculo } from '../produtos/apresentacao'
import { useRegras } from '../produtos/hooks'
import {
  useCancelarComissao,
  useCancelarVenda,
  useComissaoDaVenda,
  useContratoDaVenda,
  useProdutos,
  useSituacoesParcelas,
  useVenda,
} from './hooks'
import {
  PainelCancelamento,
  PainelFecharVenda,
  PainelObservacao,
  PainelPerderVenda,
  PainelRecebimento,
} from './PaineisAcao'
import { PainelVenda } from './PainelVenda'
import { TrilhaVenda } from './TrilhaVenda'
import { SecaoComissoesMensais } from './SecaoComissoesMensais'
import { SecaoRecebimentos } from './SecaoRecebimentos'
import estilos from './vendas.module.css'

type PainelAberto = 'editar' | 'fechar' | 'perder' | 'cancelar' | 'cancelarComissao' | 'observacao' | 'contrato' | null

export function VendaDetalhePage() {
  const id = Number(useParams().id)
  const venda = useVenda(id)
  const [painel, setPainel] = useState<PainelAberto>(null)

  if (!Number.isInteger(id) || id <= 0) {
    return (
      <>
        <PageHeader titulo="Venda não encontrada" voltar={{ para: '/vendas', texto: 'Vendas' }} />
        <EstadoVazio titulo="O endereço não indica uma venda válida." />
      </>
    )
  }

  if (venda.isPending) {
    return (
      <>
        <PageHeader titulo={`Venda #${id}`} voltar={{ para: '/vendas', texto: 'Vendas' }} />
        <Carregando />
      </>
    )
  }

  if (venda.isError) {
    return (
      <>
        <PageHeader titulo={`Venda #${id}`} voltar={{ para: '/vendas', texto: 'Vendas' }} />
        <AlertaProblema erro={venda.error} aoTentarNovamente={() => void venda.refetch()} />
      </>
    )
  }

  return <DetalheVenda venda={venda.data} painel={painel} setPainel={setPainel} />
}

/** Pendências que impedem o cancelamento, só quando os dados carregados mostram que existem. */
function descreverCancelamento(comissaoAtiva: boolean, contratoVigente: boolean): string {
  if (comissaoAtiva && contratoVigente) {
    return 'Esta venda tem comissão ativa e um contrato não cancelado. Cancele a comissão e o contrato antes de cancelar a venda.'
  }
  if (contratoVigente) {
    return 'Esta venda tem um contrato não cancelado. Cancele o contrato antes de cancelar a venda.'
  }
  if (comissaoAtiva) {
    return 'Esta venda tem comissão ativa: cancele a comissão antes de cancelar a venda.'
  }
  return 'O cancelamento é definitivo.'
}

interface PropsDetalhe {
  venda: Venda
  painel: PainelAberto
  setPainel: (p: PainelAberto) => void
}

function DetalheVenda({ venda, painel, setPainel }: PropsDetalhe) {
  const navigate = useNavigate()
  const comissao = useComissaoDaVenda(venda)
  const contrato = useContratoDaVenda(venda)
  const cancelarVenda = useCancelarVenda(venda.id)
  const cancelarComissao = useCancelarComissao(venda.id)
  const fechar = () => setPainel(null)
  const emNegociacao = venda.status === 'EM_NEGOCIACAO'
  const comissaoAtiva = comissao.data?.status === 'ATIVA'
  const contratoVigente = !!contrato.data && contrato.data.status !== 'CANCELADO'
  const aberta = emNegociacao || venda.status === 'FECHADA'

  // O modelo de cobrança sai do catálogo, que só lista produtos ativos. Sem ele, vale o que a venda indica.
  const produtos = useProdutos()
  const modelo = produtos.data?.find((p) => p.id === venda.produtoId)?.modeloCobranca
  const aceitaContrato = modelo ? modelo !== 'UNICA' : venda.valorUnico === null
  // o contrato só é etapa obrigatória se rende comissão mensal; sem isso (ex.: TEF em 2x), fica no menu
  const regras = useRegras(venda.produtoId)
  const temContrato =
    !!contrato.data || (aceitaContrato && (regras.isError || !!regras.data?.some((r) => r.recorrente)))
  // espera tudo o que decide a etapa: indicar o passo errado seria pior que demorar um instante
  const trilhaPronta =
    !produtos.isPending && !regras.isPending && (emNegociacao || (contrato.data !== undefined && comissao.data !== undefined))

  const acoesMenu: ItemMenu[] = [
    ...(emNegociacao ? [{ texto: 'Marcar como perdida', aoClicar: () => setPainel('perder') }] : []),
    ...(trilhaPronta && venda.status === 'FECHADA' && aceitaContrato && !temContrato
      ? [{ texto: 'Criar contrato', aoClicar: () => setPainel('contrato') }]
      : []),
    ...(comissaoAtiva
      ? [{ texto: 'Cancelar comissão', perigo: true, aoClicar: () => setPainel('cancelarComissao') }]
      : []),
    ...(aberta ? [{ texto: 'Cancelar venda', perigo: true, aoClicar: () => setPainel('cancelar') }] : []),
  ]

  return (
    <>
      <PageHeader
        voltar={{ para: '/vendas', texto: 'Vendas' }}
        titulo={venda.produtoNome}
        contexto={
          <>
            <StatusBadge rotulo={STATUS_VENDA[venda.status]} />
            <span className="num">Venda #{venda.id}</span>
            <Link to={`/clientes/${venda.clienteId}`}>{venda.clienteNome}</Link>
            {venda.dataVenda && <span>Vendida em {formatarData(venda.dataVenda)}</span>}
          </>
        }
        acoes={
          <>
            {emNegociacao && <Botao onClick={() => setPainel('editar')}>Editar</Botao>}
            <MenuAcoes itens={acoesMenu} />
          </>
        }
      />

      {venda.status === 'CANCELADA' && (
        <div className={estilos.cancelamento}>
          <strong>Venda cancelada em {formatarData(venda.dataCancelamento)}</strong>
          {venda.motivoCancelamento && <span>{venda.motivoCancelamento}</span>}
        </div>
      )}

      {aberta && trilhaPronta && (
        <TrilhaVenda
          venda={venda}
          comissao={comissao.data ?? null}
          contrato={contrato.data ?? null}
          temContrato={temContrato}
          aoFecharVenda={() => setPainel('fechar')}
          aoCriarContrato={() => setPainel('contrato')}
        />
      )}

      <SecaoDadosComerciais venda={venda} aoEditarObservacao={() => setPainel('observacao')} />
      {venda.dataFechamento !== null && (
        <SecaoComissao
          comissao={comissao.data}
          carregando={comissao.isPending}
          erro={comissao.error}
          aoTentarNovamente={() => void comissao.refetch()}
        />
      )}
      {comissao.data && <SecaoRecebimentos comissao={comissao.data} />}
      {contrato.data && <SecaoComissoesMensais venda={venda} />}
      {(contrato.data || contrato.isError) && <SecaoContrato contrato={contrato} />}

      {painel === 'editar' && <PainelVenda aoFechar={fechar} venda={venda} />}
      {painel === 'contrato' && (
        <PainelContrato aoFechar={fechar} venda={venda} aoSalvar={(c) => navigate(`/contratos/${c.id}`)} />
      )}
      {painel === 'fechar' && <PainelFecharVenda venda={venda} aoFechar={fechar} />}
      {painel === 'perder' && <PainelPerderVenda venda={venda} aoFechar={fechar} />}
      {painel === 'observacao' && <PainelObservacao venda={venda} aoFechar={fechar} />}
      {painel === 'cancelar' && (
      <PainelCancelamento
        aoFechar={fechar}
        titulo="Cancelar venda"
        descricao={descreverCancelamento(comissaoAtiva, contratoVigente)}
        textoBotao="Cancelar venda"
        textoSucesso="Venda cancelada"
        executar={(dados) => cancelarVenda.mutateAsync(dados)}
      />
      )}
      {comissao.data && painel === 'cancelarComissao' && (
        <PainelCancelamento
          aoFechar={fechar}
          titulo="Cancelar comissão"
          descricao="O cancelamento da comissão é definitivo. Recebimentos já registrados permanecem no histórico."
          textoBotao="Cancelar comissão"
          textoSucesso="Comissão cancelada"
          executar={(dados) => cancelarComissao.mutateAsync({ comissaoId: comissao.data!.id, dados })}
        />
      )}
    </>
  )
}

// ------------------------------------------------------- dados comerciais

function SecaoDadosComerciais({ venda, aoEditarObservacao }: { venda: Venda; aoEditarObservacao: () => void }) {
  const valores = [
    { rotulo: 'Valor', valor: venda.valorUnico },
    { rotulo: 'Adesão', valor: venda.valorAdesao },
    { rotulo: 'Mensalidade', valor: venda.valorMensalidade },
  ].filter((v) => v.valor !== null)

  return (
    <Secao titulo="Dados da venda">
      {valores.length > 0 ? (
        <dl className={estilos.destaque}>
          {valores.map((v) => (
            <div key={v.rotulo} className={estilos.valorDestaque}>
              <dt>{v.rotulo}</dt>
              <dd>{formatarMoeda(v.valor)}</dd>
            </div>
          ))}
        </dl>
      ) : (
        <p className={estilos.nota}>Nenhum valor negociado informado.</p>
      )}
      <ListaDados
        itens={[
          ...(venda.negociacaoId
            ? [{ termo: 'Negociação', valor: <LinkNegociacao id={venda.negociacaoId} /> }]
            : []),
          { termo: 'Data da venda', valor: formatarData(venda.dataVenda), numerico: true },
          { termo: 'Fechamento', valor: formatarData(venda.dataFechamento), numerico: true },
          { termo: 'Registrada em', valor: formatarDataHora(venda.criadoEm), numerico: true },
          { termo: 'Última alteração', valor: formatarDataHora(venda.atualizadoEm), numerico: true },
          {
            termo: 'Observação',
            largo: true,
            valor: (
              <span className={estilos.recebimento}>
                <span className={estilos.observacao}>{venda.observacao ?? 'Sem observação.'}</span>
                <span>
                  <Botao variante="fantasma" compacto onClick={aoEditarObservacao}>
                    {venda.observacao ? 'Editar observação' : 'Adicionar observação'}
                  </Botao>
                </span>
              </span>
            ),
          },
        ]}
      />
    </Secao>
  )
}

// ---------------------------------------------------------------- comissão

interface PropsComissao {
  comissao: Comissao | null | undefined
  carregando: boolean
  erro: unknown
  aoTentarNovamente: () => void
}

function SecaoComissao({ comissao, carregando, erro, aoTentarNovamente }: PropsComissao) {
  if (carregando) {
    return (
      <Secao titulo="Comissão">
        <Carregando />
      </Secao>
    )
  }
  if (erro) {
    return (
      <Secao titulo="Comissão">
        <AlertaProblema erro={erro} aoTentarNovamente={aoTentarNovamente} />
      </Secao>
    )
  }
  if (!comissao) {
    return (
      <Secao titulo="Comissão">
        <p className={estilos.nota}>Esta venda não tem comissão pelo fechamento.</p>
      </Secao>
    )
  }
  return <ComissaoComParcelas comissao={comissao} />
}

function ComissaoComParcelas({ comissao }: { comissao: Comissao }) {
  const parcelas = [...comissao.parcelas].sort((a, b) => a.numero - b.numero)
  const { situacoes, erro } = useSituacoesParcelas(parcelas)
  const [parcelaSelecionada, setParcelaSelecionada] = useState<ParcelaComissao | null>(null)
  const ativa = comissao.status === 'ATIVA'
  const regra = comissao.regraAplicada
  const temEstorno = parcelas.some((p) => (situacoes[p.id]?.totalEstornado ?? 0) > 0)
  const podeReceber = (s: SituacaoParcela | undefined) => ativa && !!s && s.saldoRestante > 0

  const colunas: Coluna<ParcelaComissao>[] = [
    { chave: 'numero', titulo: 'Parcela', principal: true, render: (p) => `${p.numero} de ${parcelas.length}` },
    { chave: 'prevista', titulo: 'Data prevista', alinhar: 'fim', render: (p) => formatarData(p.dataPrevistaPagamento) },
    { chave: 'valor', titulo: 'Valor', alinhar: 'fim', render: (p) => formatarMoeda(p.valor) },
    {
      chave: 'recebido',
      titulo: 'Recebido',
      alinhar: 'fim',
      render: (p) => formatarMoeda(situacoes[p.id]?.valorRecebidoLiquido),
    },
    ...(temEstorno
      ? [
          {
            chave: 'estornado',
            titulo: 'Estornado',
            alinhar: 'fim' as const,
            render: (p: ParcelaComissao) => formatarMoeda(situacoes[p.id]?.totalEstornado),
          },
        ]
      : []),
    {
      chave: 'situacao',
      titulo: 'Situação',
      render: (p) => {
        const s = situacoes[p.id]
        return s ? <StatusBadge rotulo={SITUACAO_PARCELA[s.situacao]} /> : TRACO
      },
    },
    {
      chave: 'acao',
      titulo: 'Ação',
      alinhar: 'fim',
      render: (p) =>
        podeReceber(situacoes[p.id]) ? (
          <Botao compacto onClick={() => setParcelaSelecionada(p)}>
            Registrar recebimento
          </Botao>
        ) : null,
    },
  ]

  return (
    <Secao
      titulo="Comissão"
      resumo={<StatusBadge rotulo={STATUS_COMISSAO[comissao.status]} />}
    >
      {!ativa && (
        <div className={estilos.cancelamento}>
          <strong>Comissão cancelada em {formatarData(comissao.dataCancelamento)}</strong>
          {comissao.motivoCancelamento && <span>{comissao.motivoCancelamento}</span>}
        </div>
      )}
      <dl className={estilos.destaque}>
        <div className={estilos.valorDestaque}>
          <dt>Você recebe no total</dt>
          <dd>{formatarMoeda(comissao.valorTotal)}</dd>
        </div>
      </dl>
      <p className={estilos.nota}>
        {descreverCalculo(regra)}, calculado sobre {formatarMoeda(comissao.valorBase)}. Regra: {regra.nome}.
      </p>

      {erro !== null && <AlertaProblema erro={erro} titulo="Não foi possível carregar a situação das parcelas" />}

      <ReguaParcelas
        parcelas={parcelas}
        situacoes={situacoes}
        cancelada={!ativa}
        aoSelecionar={setParcelaSelecionada}
        selecionavel={(_, s) => podeReceber(s)}
      />

      <Tabela legenda="Parcelas da comissão" colunas={colunas} linhas={parcelas} chaveLinha={(p) => p.id} />

      {parcelaSelecionada && (
        <PainelRecebimento
          parcela={parcelaSelecionada}
          situacao={situacoes[parcelaSelecionada.id]}
          totalParcelas={parcelas.length}
          aoFechar={() => setParcelaSelecionada(null)}
        />
      )}
    </Secao>
  )
}

// ---------------------------------------------------------------- contrato

function SecaoContrato({ contrato }: { contrato: ReturnType<typeof useContratoDaVenda> }) {
  const titulo = 'Contrato'
  if (contrato.isError) {
    return (
      <Secao titulo={titulo}>
        <AlertaProblema erro={contrato.error} aoTentarNovamente={() => void contrato.refetch()} />
      </Secao>
    )
  }
  const c = contrato.data
  if (!c) return null
  return (
    <Secao
      titulo={titulo}
      resumo={<StatusBadge rotulo={STATUS_CONTRATO[c.status]} />}
      acoes={
        <BotaoLink to={`/contratos/${c.id}`} compacto>
          Abrir contrato
        </BotaoLink>
      }
    >
      <ListaDados
        itens={[
          { termo: 'Contrato', valor: <Link to={`/contratos/${c.id}`}>#{c.id}</Link>, numerico: true },
          { termo: 'Início', valor: formatarData(c.dataInicio), numerico: true },
          { termo: 'Fim', valor: c.dataFim ? formatarData(c.dataFim) : 'Sem data de fim', numerico: true },
          { termo: 'Mensalidade', valor: formatarMoeda(c.valorMensalidade), numerico: true },
          { termo: 'Dia de vencimento', valor: c.diaVencimento ?? TRACO, numerico: true },
          ...(c.observacao ? [{ termo: 'Observação', valor: c.observacao, largo: true }] : []),
        ]}
      />
    </Secao>
  )
}
