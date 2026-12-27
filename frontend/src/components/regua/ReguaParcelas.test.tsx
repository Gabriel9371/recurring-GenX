import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { ParcelaComissao, SituacaoParcela } from '../../api/types'
import { proporcoesVisuais } from './proporcoes'
import { ReguaParcelas } from './ReguaParcelas'

const parcelas: ParcelaComissao[] = [
  { id: 11, numero: 2, valor: 100, dataPrevistaPagamento: '2026-02-10' },
  { id: 10, numero: 1, valor: 100, dataPrevistaPagamento: '2026-01-10' },
]

function situacao(parcial: Partial<SituacaoParcela> & Pick<SituacaoParcela, 'parcelaComissaoId'>): SituacaoParcela {
  return {
    comissaoId: 1,
    numero: 1,
    valorParcela: 100,
    totalRecebido: 0,
    totalEstornado: 0,
    valorRecebidoLiquido: 0,
    saldoRestante: 100,
    situacao: 'EM_ABERTO',
    ...parcial,
  }
}

describe('proporcoesVisuais', () => {
  it('usa os valores da API apenas como frações visuais', () => {
    const s = situacao({
      parcelaComissaoId: 10,
      totalRecebido: 80,
      totalEstornado: 30,
      valorRecebidoLiquido: 50,
      saldoRestante: 50,
      situacao: 'PARCIALMENTE_RECEBIDA',
    })
    expect(proporcoesVisuais(s)).toEqual({ liquido: 0.5, estornado: 0.3 })
  })

  it('limita as frações a uma célula cheia', () => {
    const s = situacao({ parcelaComissaoId: 10, valorRecebidoLiquido: 150, totalEstornado: 20 })
    expect(proporcoesVisuais(s)).toEqual({ liquido: 1, estornado: 0 })
  })

  it('devolve zero sem situação ou com parcela zerada', () => {
    expect(proporcoesVisuais(undefined)).toEqual({ liquido: 0, estornado: 0 })
    expect(proporcoesVisuais(situacao({ parcelaComissaoId: 1, valorParcela: 0, valorRecebidoLiquido: 0 }))).toEqual({
      liquido: 0,
      estornado: 0,
    })
  })
})

describe('ReguaParcelas', () => {
  const situacoes = {
    10: situacao({
      parcelaComissaoId: 10,
      totalRecebido: 100,
      valorRecebidoLiquido: 100,
      saldoRestante: 0,
      situacao: 'QUITADA',
    }),
    11: situacao({ parcelaComissaoId: 11, numero: 2 }),
  }

  it('ordena as parcelas e descreve a situação informada pela API', () => {
    render(<ReguaParcelas parcelas={parcelas} situacoes={situacoes} />)
    const celulas = screen.getAllByRole('img')
    expect(celulas).toHaveLength(2)
    expect(celulas[0]).toHaveAccessibleName(/Parcela 1 de 2.*Recebida.*falta receber R\$\s0,00/)
    expect(celulas[1]).toHaveAccessibleName(/Parcela 2 de 2.*A receber/)
  })

  it('só deixa clicar nas parcelas selecionáveis', async () => {
    const aoSelecionar = vi.fn()
    render(
      <ReguaParcelas
        parcelas={parcelas}
        situacoes={situacoes}
        aoSelecionar={aoSelecionar}
        selecionavel={(_, s) => !!s && s.saldoRestante > 0}
      />,
    )
    const botoes = screen.getAllByRole('button')
    expect(botoes).toHaveLength(1)
    await userEvent.click(botoes[0])
    expect(aoSelecionar).toHaveBeenCalledWith(expect.objectContaining({ id: 11 }))
  })

  it('descreve parcela sem data prevista (a API pode devolver null)', () => {
    render(
      <ReguaParcelas
        parcelas={[{ id: 20, numero: 1, valor: 50, dataPrevistaPagamento: null }]}
        situacoes={{ 20: situacao({ parcelaComissaoId: 20, valorParcela: 50, saldoRestante: 50 }) }}
      />,
    )
    expect(screen.getByRole('img')).toHaveAccessibleName(/sem data prevista/)
    expect(screen.getByText('Sem previsão')).toBeInTheDocument()
  })

  it('desativa a interação quando a comissão está cancelada', () => {
    render(<ReguaParcelas parcelas={parcelas} situacoes={situacoes} cancelada aoSelecionar={() => {}} />)
    expect(screen.queryAllByRole('button')).toHaveLength(0)
  })
})
