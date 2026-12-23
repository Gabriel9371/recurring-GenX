import { useForm, useWatch } from 'react-hook-form'
import { Link } from 'react-router'
import type { Negociacao, Venda } from '../../api/types'
import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { CampoSelecao } from '../../components/Campos'
import { AlertaProblema, Carregando, EstadoVazio } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { formatarMoeda } from '../../lib/format'
import { useVendas } from '../vendas/hooks'
import { useVincularVenda } from './hooks'

/** Maior página aceita pela API. */
const LIMITE = 100

function descreverVenda(venda: Venda): string {
  const valores = [
    venda.valorUnico !== null && `${formatarMoeda(venda.valorUnico)} único`,
    venda.valorAdesao !== null && `${formatarMoeda(venda.valorAdesao)} adesão`,
    venda.valorMensalidade !== null && `${formatarMoeda(venda.valorMensalidade)} mensal`,
  ].filter(Boolean)
  return `#${venda.id} ${venda.produtoNome}${valores.length ? ` (${valores.join(', ')})` : ''}`
}

interface Props {
  negociacao: Negociacao
  aoFechar: () => void
}

/**
 * Vincula uma venda existente. As opções vêm da pesquisa de vendas da API
 * (mesmo cliente, em negociação); quem decide se o vínculo vale é o backend.
 */
export function PainelVincularVenda({ negociacao, aoFechar }: Props) {
  const { avisar } = useAvisos()
  const vincular = useVincularVenda(negociacao.id)
  const vendas = useVendas({ clienteId: negociacao.clienteId, status: 'EM_NEGOCIACAO', tamanho: LIMITE })
  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<{ vendaId: string }>({ defaultValues: { vendaId: '' } })

  const vendaId = Number(useWatch({ control, name: 'vendaId' }))
  const opcoes = vendas.data?.conteudo.filter((v) => v.negociacaoId !== negociacao.id) ?? []
  const escolhida = opcoes.find((v) => v.id === vendaId)
  const listaParcial = !!vendas.data && vendas.data.totalElementos > vendas.data.conteudo.length

  const enviar = handleSubmit((v) =>
    vincular.mutate(Number(v.vendaId), {
      onSuccess: () => {
        avisar('Venda vinculada')
        aoFechar()
      },
    }),
  )

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      titulo="Vincular venda"
      descricao={`Vendas de ${negociacao.clienteNome} que ainda estão em negociação.`}
      aoEnviar={enviar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Cancelar</Botao>
          <Botao type="submit" variante="primario" ocupado={vincular.isPending} disabled={opcoes.length === 0}>
            Vincular venda
          </Botao>
        </>
      }
    >
      {vincular.isError && <AlertaProblema erro={vincular.error} />}
      {vendas.isPending ? (
        <Carregando />
      ) : vendas.isError ? (
        <AlertaProblema erro={vendas.error} aoTentarNovamente={() => void vendas.refetch()} />
      ) : opcoes.length === 0 ? (
        <EstadoVazio titulo="Nenhuma venda disponível para vincular.">
          <p>
            Registre uma venda em <Link to={`/clientes/${negociacao.clienteId}`}>{negociacao.clienteNome}</Link> e
            escolha esta negociação no cadastro.
          </p>
        </EstadoVazio>
      ) : (
        <CampoSelecao
          rotulo="Venda"
          erro={errors.vendaId?.message}
          dica={
            escolhida?.negociacaoId
              ? `Esta venda está na negociação #${escolhida.negociacaoId}. Ao vincular, ela passa para esta.`
              : listaParcial
                ? `Mostrando vendas entre as ${LIMITE} primeiras. Para outra, edite a venda e escolha a negociação.`
                : undefined
          }
          {...register('vendaId', { required: 'Escolha a venda.' })}
        >
          <option value="">Escolha uma venda</option>
          {opcoes.map((v) => (
            <option key={v.id} value={v.id}>
              {descreverVenda(v)}
            </option>
          ))}
        </CampoSelecao>
      )}
    </Painel>
  )
}
