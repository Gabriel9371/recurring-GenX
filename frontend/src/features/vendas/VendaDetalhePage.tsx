import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import type { Comissao, ParcelaComissao, Recebimento, SituacaoParcela, Venda } from '../../api/types'
import { Botao, BotaoLink } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { ReguaParcelas } from '../../components/regua/ReguaParcelas'
import { ListaDados, Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { Tabela, type Coluna } from '../../components/Tabela'
import { formatarData, formatarDataHora, formatarMoeda, formatarPercentual, TRACO } from '../../lib/format'
import { BASE_CALCULO, SITUACAO_PARCELA, STATUS_COMISSAO, STATUS_CONTRATO, STATUS_VENDA, TIPO_CALCULO } from '../../lib/labels'
import { PainelContrato } from '../contratos/PainelContrato'
import { LinkNegociacao } from '../negociacoes/LinkNegociacao'
import {
  useCancelarComissao,
  useCancelarVenda,
  useComissaoDaVenda,
  useContratoDaVenda,
  useEstornos,
  useProdutos,
  useRecebimentos,
  useSituacoesParcelas,
  useVenda,
} from './hooks'
import {
  PainelCancelamento,
  PainelEstorno,
  PainelFecharVenda,
  PainelObservacao,
  PainelPerderVenda,
  PainelRecebimento,
} from './PaineisAcao'
import { PainelVenda } from './PainelVenda'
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
    return 'Esta venda tem comissão ativa: a API só aceita o cancelamento depois que a comissão for cancelada.'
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
          emNegociacao ? (
            <>
              <Botao onClick={() => setPainel('editar')}>Editar</Botao>
              <Botao onClick={() => setPainel('perder')}>Marcar como perdida</Botao>
              <Botao variante="perigo" onClick={() => setPainel('cancelar')}>
                Cancelar venda
              </Botao>
              <Botao variante="primario" onClick={() => setPainel('fechar')}>
                Fechar venda
              </Botao>
            </>
          ) : venda.status === 'FECHADA' ? (
            <Botao variante="perigo" onClick={() => setPainel('cancelar')}>
              Cancelar venda
            </Botao>
          ) : null
        }
      />

      {venda.status === 'CANCELADA' && (
        <div className={estilos.cancelamento}>
          <strong>Venda cancelada em {formatarData(venda.dataCancelamento)}</strong>
          {venda.motivoCancelamento && <span>{venda.motivoCancelamento}</span>}
        </div>
      )}

      <SecaoDadosComerciais venda={venda} aoEditarObservacao={() => setPainel('observacao')} />
      <SecaoComissao
        venda={venda}
        comissao={comissao.data}
        carregando={comissao.isPending && comissao.fetchStatus !== 'idle'}
        erro={comissao.error}
        aoTentarNovamente={() => void comissao.refetch()}
        aoCancelar={() => setPainel('cancelarComissao')}
      />
      {comissao.data && <SecaoRecebimentos comissao={comissao.data} />}
      <SecaoContrato venda={venda} contrato={contrato} aoCriar={() => setPainel('contrato')} />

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
    { rotulo: 'Valor único', valor: venda.valorUnico },
    { rotulo: 'Adesão', valor: venda.valorAdesao },
    { rotulo: 'Mensalidade', valor: venda.valorMensalidade },
  ].filter((v) => v.valor !== null)

  return (
    <Secao titulo="Dados comerciais">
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
          { termo: 'Cliente', valor: <Link to={`/clientes/${venda.clienteId}`}>{venda.clienteNome}</Link> },
          { termo: 'Produto', valor: venda.produtoNome },
          { termo: 'Negociação', valor: venda.negociacaoId ? <LinkNegociacao id={venda.negociacaoId} /> : 'Sem negociação vinculada' },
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
  venda: Venda
  comissao: Comissao | null | undefined
  carregando: boolean
  erro: unknown
  aoTentarNovamente: () => void
  aoCancelar: () => void
}

function SecaoComissao({ venda, comissao, carregando, erro, aoTentarNovamente, aoCancelar }: PropsComissao) {
  if (venda.status === 'EM_NEGOCIACAO' || venda.dataFechamento === null) {
    return (
      <Secao titulo="Comissão">
        <p className={estilos.nota}>
          {venda.status === 'EM_NEGOCIACAO'
            ? 'A comissão é gerada pela API quando a venda é fechada, com a regra vigente do produto na data da venda.'
            : 'Esta venda não foi fechada e não tem comissão.'}
        </p>
      </Secao>
    )
  }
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
        <p className={estilos.nota}>Esta venda não tem comissão registrada.</p>
      </Secao>
    )
  }
  return <ComissaoComParcelas comissao={comissao} aoCancelar={aoCancelar} />
}

function ComissaoComParcelas({ comissao, aoCancelar }: { comissao: Comissao; aoCancelar: () => void }) {
  const parcelas = [...comissao.parcelas].sort((a, b) => a.numero - b.numero)
  const { situacoes, erro } = useSituacoesParcelas(parcelas)
  const [parcelaSelecionada, setParcelaSelecionada] = useState<ParcelaComissao | null>(null)
  const ativa = comissao.status === 'ATIVA'
  const regra = comissao.regraAplicada
  const podeReceber = (s: SituacaoParcela | undefined) => ativa && !!s && s.saldoRestante > 0

  const colunas: Coluna<ParcelaComissao>[] = [
    { chave: 'numero', titulo: 'Parcela', principal: true, render: (p) => `${p.numero} de ${parcelas.length}` },
    { chave: 'prevista', titulo: 'Prevista', alinhar: 'fim', render: (p) => formatarData(p.dataPrevistaPagamento) },
    { chave: 'valor', titulo: 'Valor', alinhar: 'fim', render: (p) => formatarMoeda(p.valor) },
    {
      chave: 'liquido',
      titulo: 'Recebido líquido',
      alinhar: 'fim',
      render: (p) => formatarMoeda(situacoes[p.id]?.valorRecebidoLiquido),
    },
    {
      chave: 'estornado',
      titulo: 'Estornado',
      alinhar: 'fim',
      render: (p) => {
        const s = situacoes[p.id]
        return s && s.totalEstornado > 0 ? <span className={estilos.estornoValor}>{formatarMoeda(s.totalEstornado)}</span> : formatarMoeda(s?.totalEstornado)
      },
    },
    { chave: 'saldo', titulo: 'Saldo', alinhar: 'fim', render: (p) => formatarMoeda(situacoes[p.id]?.saldoRestante) },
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
          <Botao variante="fantasma" compacto onClick={() => setParcelaSelecionada(p)}>
            Registrar recebimento
          </Botao>
        ) : null,
    },
  ]

  return (
    <Secao
      titulo="Comissão"
      resumo={<StatusBadge rotulo={STATUS_COMISSAO[comissao.status]} />}
      acoes={
        ativa ? (
          <Botao variante="perigo" compacto onClick={aoCancelar}>
            Cancelar comissão
          </Botao>
        ) : null
      }
    >
      {!ativa && (
        <div className={estilos.cancelamento}>
          <strong>Comissão cancelada em {formatarData(comissao.dataCancelamento)}</strong>
          {comissao.motivoCancelamento && <span>{comissao.motivoCancelamento}</span>}
        </div>
      )}
      <dl className={estilos.destaque}>
        <div className={estilos.valorDestaque}>
          <dt>Total da comissão</dt>
          <dd>{formatarMoeda(comissao.valorTotal)}</dd>
        </div>
        <div className={estilos.valorDestaque}>
          <dt>Base de cálculo</dt>
          <dd>{formatarMoeda(comissao.valorBase)}</dd>
        </div>
      </dl>
      <p className={estilos.regraResumo}>
        <span>
          Regra <strong>{regra.nome}</strong>
        </span>
        <span>
          Base <strong>{BASE_CALCULO[regra.baseCalculo]}</strong>
        </span>
        <span>
          Cálculo <strong>{TIPO_CALCULO[regra.tipoCalculo]}</strong>
        </span>
        {regra.percentual !== null && (
          <span>
            Percentual <strong className="num">{formatarPercentual(regra.percentual)}</strong>
          </span>
        )}
        {regra.valorFixo !== null && (
          <span>
            Valor fixo <strong className="num">{formatarMoeda(regra.valorFixo)}</strong>
          </span>
        )}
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

// ------------------------------------------------- recebimentos e estornos

function EstornosDoRecebimento({ recebimento }: { recebimento: Recebimento }) {
  const temEstornos = recebimento.totalEstornado > 0
  const estornos = useEstornos(recebimento.id, temEstornos)
  if (!temEstornos) return null
  if (estornos.isPending) return <span className={estilos.textoSecundario}>Carregando estornos…</span>
  if (estornos.isError) return <AlertaProblema erro={estornos.error} titulo="Não foi possível carregar os estornos" />
  return (
    <ul className={estilos.estornos} aria-label={`Estornos do recebimento ${recebimento.id}`}>
      {estornos.data.map((e) => (
        <li key={e.id}>
          <span className={`${estilos.estornoValor} num`}>−{formatarMoeda(e.valor)}</span>
          <span className="num">{formatarData(e.dataEstorno)}</span>
          <span className={estilos.textoSecundario}>{e.motivo}</span>
        </li>
      ))}
    </ul>
  )
}

function SecaoRecebimentos({ comissao }: { comissao: Comissao }) {
  const recebimentos = useRecebimentos(comissao.id)
  const [estornando, setEstornando] = useState<Recebimento | null>(null)

  const colunas: Coluna<Recebimento>[] = [
    {
      chave: 'recebimento',
      titulo: 'Recebimento',
      principal: true,
      render: (r) => (
        <span className={estilos.recebimento}>
          <span>
            <span className="num">{formatarData(r.dataRecebimento)}</span>
            <span className={estilos.textoSecundario}> na parcela {r.parcelaNumero}</span>
          </span>
          {r.observacao && <span className={estilos.textoSecundario}>{r.observacao}</span>}
          <EstornosDoRecebimento recebimento={r} />
        </span>
      ),
    },
    { chave: 'valor', titulo: 'Valor recebido', alinhar: 'fim', render: (r) => formatarMoeda(r.valor) },
    {
      chave: 'estornado',
      titulo: 'Estornado',
      alinhar: 'fim',
      render: (r) =>
        r.totalEstornado > 0 ? (
          <span className={estilos.estornoValor}>{formatarMoeda(r.totalEstornado)}</span>
        ) : (
          formatarMoeda(r.totalEstornado)
        ),
    },
    { chave: 'liquido', titulo: 'Líquido', alinhar: 'fim', render: (r) => formatarMoeda(r.valorLiquido) },
    {
      chave: 'acao',
      titulo: 'Ação',
      alinhar: 'fim',
      render: (r) =>
        r.valorLiquido > 0 ? (
          <Botao variante="fantasma" compacto onClick={() => setEstornando(r)}>
            Estornar
          </Botao>
        ) : null,
    },
  ]

  return (
    <Secao titulo="Recebimentos e estornos">
      {recebimentos.isPending ? (
        <Carregando />
      ) : recebimentos.isError ? (
        <AlertaProblema erro={recebimentos.error} aoTentarNovamente={() => void recebimentos.refetch()} />
      ) : recebimentos.data.length === 0 ? (
        <p className={estilos.nota}>
          Nenhum recebimento registrado.
          {comissao.status === 'ATIVA' && ' Use a régua ou a tabela de parcelas para registrar o primeiro.'}
        </p>
      ) : (
        <Tabela
          legenda="Recebimentos da comissão"
          colunas={colunas}
          linhas={[...recebimentos.data].sort((a, b) => a.dataRecebimento.localeCompare(b.dataRecebimento) || a.id - b.id)}
          chaveLinha={(r) => r.id}
        />
      )}
      {estornando && <PainelEstorno recebimento={estornando} aoFechar={() => setEstornando(null)} />}
    </Secao>
  )
}

// ---------------------------------------------------------------- contrato

interface PropsContrato {
  venda: Venda
  contrato: ReturnType<typeof useContratoDaVenda>
  aoCriar: () => void
}

function SecaoContrato({ venda, contrato, aoCriar }: PropsContrato) {
  const titulo = 'Contrato vinculado'
  if (venda.dataFechamento === null) {
    return (
      <Secao titulo={titulo}>
        <p className={estilos.nota}>Contratos só existem para vendas fechadas.</p>
      </Secao>
    )
  }
  if (contrato.isPending) {
    return (
      <Secao titulo={titulo}>
        <Carregando />
      </Secao>
    )
  }
  if (contrato.isError) {
    return (
      <Secao titulo={titulo}>
        <AlertaProblema erro={contrato.error} aoTentarNovamente={() => void contrato.refetch()} />
      </Secao>
    )
  }
  const c = contrato.data
  if (!c) return <SemContrato titulo={titulo} venda={venda} aoCriar={aoCriar} />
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

/**
 * O modelo de cobrança não vem na venda: sai do catálogo. Se o catálogo não
 * responder, a criação continua disponível e quem decide é a API.
 */
function SemContrato({ titulo, venda, aoCriar }: { titulo: string; venda: Venda; aoCriar: () => void }) {
  const produtos = useProdutos()
  if (venda.status !== 'FECHADA') {
    return (
      <Secao titulo={titulo}>
        <p className={estilos.nota}>Nenhum contrato vinculado. Só vendas fechadas podem receber contrato.</p>
      </Secao>
    )
  }
  const cobrancaUnica = produtos.data?.find((p) => p.id === venda.produtoId)?.modeloCobranca === 'UNICA'
  return (
    <Secao
      titulo={titulo}
      acoes={
        produtos.isPending || cobrancaUnica ? undefined : (
          <Botao compacto onClick={aoCriar}>
            Criar contrato
          </Botao>
        )
      }
    >
      <p className={estilos.nota}>
        {cobrancaUnica
          ? 'Este produto tem cobrança única, então a venda não gera contrato.'
          : 'Nenhum contrato vinculado a esta venda.'}
      </p>
    </Secao>
  )
}
