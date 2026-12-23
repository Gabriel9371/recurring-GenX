import { useState } from 'react'
import { Link, useParams } from 'react-router'
import type { Contrato } from '../../api/types'
import { Botao, type VarianteBotao } from '../../components/Botao'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { PageHeader } from '../../components/PageHeader'
import { ListaDados, Secao } from '../../components/Secao'
import { StatusBadge } from '../../components/StatusBadge'
import { formatarData, formatarDataHora, formatarMoeda } from '../../lib/format'
import { STATUS_CONTRATO } from '../../lib/labels'
import { ACOES_POR_STATUS, vigenciaEncerrada, type AcaoContrato } from './acoes'
import { descreverVencimento } from './apresentacao'
import estilos from './contratos.module.css'
import { useContrato } from './hooks'
import { PainelContrato } from './PainelContrato'
import { PainelRenovacao } from './PainelRenovacao'
import { PainelStatusContrato } from './PainelStatusContrato'
import { SecaoHistorico, SecaoRenovacoes } from './SecoesRegistro'

const VOLTAR = { para: '/contratos', texto: 'Contratos' }

const BOTOES: Record<AcaoContrato, string> = {
  ativar: 'Ativar contrato',
  reativar: 'Reativar contrato',
  renovar: 'Renovar',
  suspender: 'Suspender',
  editar: 'Editar',
  cancelar: 'Cancelar contrato',
}

export function ContratoDetalhePage() {
  const id = Number(useParams().id)
  const contrato = useContrato(id)

  if (!Number.isInteger(id) || id <= 0) {
    return (
      <>
        <PageHeader titulo="Contrato não encontrado" voltar={VOLTAR} />
        <EstadoVazio titulo="O endereço não indica um contrato válido." />
      </>
    )
  }
  if (contrato.isPending) {
    return (
      <>
        <PageHeader titulo={`Contrato #${id}`} voltar={VOLTAR} />
        <Carregando />
      </>
    )
  }
  if (contrato.isError) {
    return (
      <>
        <PageHeader titulo={`Contrato #${id}`} voltar={VOLTAR} />
        <AlertaProblema erro={contrato.error} aoTentarNovamente={() => void contrato.refetch()} />
      </>
    )
  }
  return <DetalheContrato key={contrato.data.id} contrato={contrato.data} />
}

function DetalheContrato({ contrato }: { contrato: Contrato }) {
  // 'vencimento': edição aberta a partir da ativação, para preencher o dia que falta
  const [painel, setPainel] = useState<AcaoContrato | 'vencimento' | null>(null)
  const fechar = () => setPainel(null)
  const acoes = ACOES_POR_STATUS[contrato.status]
  const linkCliente = <Link to={`/clientes/${contrato.clienteId}`}>{contrato.clienteNome}</Link>

  // a primeira ação do status é a principal e fica por último, como nas outras telas
  const variante = (acao: AcaoContrato): VarianteBotao =>
    acao === 'cancelar' ? 'perigo' : acao === acoes[0] ? 'primario' : 'secundario'

  return (
    <>
      <PageHeader
        voltar={VOLTAR}
        titulo={contrato.produtoNome}
        contexto={
          <>
            <StatusBadge rotulo={STATUS_CONTRATO[contrato.status]} />
            <span className="num">Contrato #{contrato.id}</span>
            {linkCliente}
          </>
        }
        acoes={
          acoes.length > 0 ? (
            <>
              {[...acoes.slice(1), acoes[0]].map((acao) => (
                <Botao key={acao} variante={variante(acao)} onClick={() => setPainel(acao)}>
                  {BOTOES[acao]}
                </Botao>
              ))}
            </>
          ) : null
        }
      />

      {vigenciaEncerrada(contrato) && (
        <div className={estilos.aviso} role="note">
          <p className={estilos.avisoTitulo}>A vigência terminou em {formatarData(contrato.dataFim)}</p>
          <p>O cadastro continua como ativo: nada muda sozinho. Renove, suspenda ou cancele se for o caso.</p>
        </div>
      )}

      <Secao titulo="Dados do contrato">
        <ListaDados
          itens={[
            { termo: 'Mensalidade', valor: formatarMoeda(contrato.valorMensalidade), numerico: true },
            { termo: 'Vencimento', valor: descreverVencimento(contrato.diaVencimento), numerico: true },
            { termo: 'Início da vigência', valor: formatarData(contrato.dataInicio), numerico: true },
            {
              termo: 'Fim da vigência',
              valor: contrato.dataFim ? formatarData(contrato.dataFim) : 'Sem data de fim',
              numerico: true,
            },
            { termo: 'Cliente', valor: linkCliente },
            {
              termo: 'Venda de origem',
              valor: <Link to={`/vendas/${contrato.vendaId}`}>Venda #{contrato.vendaId}</Link>,
              numerico: true,
            },
            { termo: 'Criado em', valor: formatarDataHora(contrato.criadoEm), numerico: true },
            { termo: 'Última alteração', valor: formatarDataHora(contrato.atualizadoEm), numerico: true },
            { termo: 'Observação', valor: contrato.observacao ?? 'Sem observação.', largo: true },
          ]}
        />
      </Secao>

      <SecaoRenovacoes contratoId={contrato.id} />
      <SecaoHistorico contratoId={contrato.id} />

      {painel === 'editar' && <PainelContrato contrato={contrato} aoFechar={fechar} />}
      {painel === 'vencimento' && (
        <PainelContrato
          contrato={contrato}
          pedirVencimento
          aoFechar={fechar}
          aoSalvar={() => setPainel(contrato.status === 'SUSPENSO' ? 'reativar' : 'ativar')}
        />
      )}
      {painel === 'renovar' && <PainelRenovacao contrato={contrato} aoFechar={fechar} />}
      {(painel === 'ativar' || painel === 'reativar' || painel === 'suspender' || painel === 'cancelar') && (
        <PainelStatusContrato
          acao={painel}
          contrato={contrato}
          aoFechar={fechar}
          aoInformarVencimento={() => setPainel('vencimento')}
        />
      )}
    </>
  )
}
