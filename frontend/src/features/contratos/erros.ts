import { ApiError } from '../../api/client'

/** Os padrões são comparados com a mensagem sem acentos. */
const EXPLICACOES: [RegExp, string][] = [
  [/ja possui contrato/i, 'Esta venda já tem um contrato. Recarregue a página da venda para abri-lo.'],
  [
    /exige produto recorrente/i,
    'O produto desta venda tem cobrança única. Só vendas de produtos recorrentes podem ter contrato.',
  ],
  [/so pode ficar .* com a venda FECHADA/i, 'A venda de origem não está mais fechada, então o contrato só pode ser cancelado.'],
  [/cancelado: nao pode ser renovado/i, 'Este contrato está cancelado e não pode ser renovado.'],
  [/exige venda FECHADA/i, 'Só vendas fechadas podem ter contrato.'],
  [
    /exige dia de vencimento/i,
    'Contratos ativos ou suspensos precisam de um dia de vencimento. Edite o contrato e informe o dia.',
  ],
  [/data de fim do contrato nao pode ser anterior/i, 'A data de fim precisa ser igual ou posterior à de início.'],
  [/fim do periodo nao pode ser anterior/i, 'O fim do período precisa ser igual ou posterior ao início.'],
  [/^Registro nao encontrado: Contrato/i, 'Este contrato não foi encontrado.'],
  [/^Registro nao encontrado: Venda/i, 'A venda deste contrato não foi encontrada.'],
  [/campos sao invalidos/i, 'Confira os campos indicados.'],
  // recusa sem causa informada: não supõe qual regra foi violada
  [/violam uma regra de integridade/i, 'A operação foi recusada porque os dados não atendem a uma regra do sistema.'],
]

/**
 * Reescreve as recusas conhecidas de contrato em linguagem de uso e leva o erro
 * de período para o campo de fim. O que não é reconhecido passa como veio.
 */
export function explicarErroContrato(erro: unknown, campoFim: string): unknown {
  if (!(erro instanceof ApiError)) return erro
  const semAcentos = erro.message.normalize('NFD').replace(/\p{M}/gu, '')
  const mensagem = EXPLICACOES.find(([padrao]) => padrao.test(semAcentos))?.[1] ?? erro.message
  const erros = erro.erros.map((e) =>
    e.campo === 'periodoValido'
      ? { campo: campoFim, mensagem: 'Precisa ser igual ou posterior ao início.' }
      : e,
  )
  return new ApiError(erro.status, mensagem, erro.codigo, erros)
}
