import { fireEvent, render, screen } from '@testing-library/react'
import { beforeAll, expect, it, vi } from 'vitest'
import { simularDialogo } from '../test/api'
import { Painel } from './Painel'

beforeAll(simularDialogo)

it('clique no fundo fecha uma confirmação simples', () => {
  const aoFechar = vi.fn()
  render(
    <Painel aberto aoFechar={aoFechar} titulo="Confirmar">
      <p>Texto</p>
    </Painel>,
  )
  fireEvent.click(screen.getByRole('dialog'))
  expect(aoFechar).toHaveBeenCalledOnce()
})

it('clique no fundo não descarta um formulário; o botão de fechar continua valendo', () => {
  const aoFechar = vi.fn()
  render(
    <Painel aberto aoFechar={aoFechar} titulo="Editar" aoEnviar={vi.fn()}>
      <input aria-label="Nome" />
    </Painel>,
  )
  fireEvent.click(screen.getByRole('dialog'))
  expect(aoFechar).not.toHaveBeenCalled()
  fireEvent.click(screen.getByRole('button', { name: 'Fechar painel' }))
  expect(aoFechar).toHaveBeenCalledOnce()
})
