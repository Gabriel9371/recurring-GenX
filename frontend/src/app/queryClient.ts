import { QueryClient } from '@tanstack/react-query'
import { ApiError } from '../api/client'

export function criarQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        refetchOnWindowFocus: false,
        // 4xx não melhora com nova tentativa; falha de conexão tenta uma vez.
        retry: (tentativas, erro) => {
          if (erro instanceof ApiError && erro.status >= 400 && erro.status < 500) return false
          return tentativas < 1
        },
      },
      mutations: { retry: false },
    },
  })
}
