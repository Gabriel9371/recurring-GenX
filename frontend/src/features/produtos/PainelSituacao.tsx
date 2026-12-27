import { useAvisos } from '../../components/avisosContexto'
import { Botao } from '../../components/Botao'
import { AlertaProblema } from '../../components/Estados'
import { Painel } from '../../components/Painel'
import { useDefinirSituacao, type TipoItemCatalogo } from './hooks'

const TEXTOS: Record<TipoItemCatalogo, { nome: string; aviso: string; inativar: string; reativar: string }> = {
  categoria: {
    nome: 'categoria',
    aviso: 'Categoria',
    inativar: 'Ela deixa de aparecer para novos produtos. Os produtos que já estão nela continuam como estão.',
    reativar: 'Ela volta a aparecer para novos produtos.',
  },
  produto: {
    nome: 'produto',
    aviso: 'Produto',
    inativar: 'Ele deixa de aparecer para novas vendas. As vendas e os contratos existentes não mudam.',
    reativar: 'Ele volta a aparecer para novas vendas.',
  },
  regra: {
    nome: 'regra',
    aviso: 'Regra',
    inativar:
      'Ela deixa de valer para novos fechamentos. Sem outra regra em vigor, as vendas deste produto não podem ser fechadas. Se for uma regra mensal, os contratos param de gerar comissão. As já geradas não mudam.',
    reativar: 'Ela volta a valer no período definido nela, se nenhuma outra regra ativa do mesmo tipo cobrir as mesmas datas.',
  },
}

interface Props {
  tipo: TipoItemCatalogo
  item: { id: number; nome: string; ativo: boolean }
  aoFechar: () => void
}

/** Confirmação para inativar ou reativar um item do catálogo. */
export function PainelSituacao({ tipo, item, aoFechar }: Props) {
  const { avisar } = useAvisos()
  const definir = useDefinirSituacao(tipo)
  const textos = TEXTOS[tipo]
  const acao = item.ativo ? 'Inativar' : 'Reativar'

  function confirmar() {
    definir.mutate(
      { id: item.id, ativo: !item.ativo },
      {
        onSuccess: () => {
          const genero = tipo === 'produto' ? 'o' : 'a'
          avisar(`${textos.aviso} ${item.ativo ? 'inativad' : 'reativad'}${genero}`)
          aoFechar()
        },
      },
    )
  }

  return (
    <Painel
      aberto
      aoFechar={aoFechar}
      forma="central"
      titulo={`${acao} ${textos.nome}?`}
      descricao={item.ativo ? textos.inativar : textos.reativar}
      rodape={
        <>
          <Botao onClick={aoFechar}>Voltar</Botao>
          <Botao variante={item.ativo ? 'perigo' : 'primario'} ocupado={definir.isPending} onClick={confirmar}>
            {`${acao} ${textos.nome}`}
          </Botao>
        </>
      }
    >
      {definir.isError && <AlertaProblema erro={definir.error} />}
      <p>{item.nome}</p>
    </Painel>
  )
}
