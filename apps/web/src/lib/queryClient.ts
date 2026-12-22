import { MutationCache, QueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { getErrorMessage, getErrorStatus } from './api.ts'

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 10_000,
      // Lỗi 4xx có thử lại cũng vậy
      retry: (count, error) => (getErrorStatus(error) ?? 500) >= 500 && count < 2,
    },
  },
  mutationCache: new MutationCache({
    onError: (error) => toast.error(getErrorMessage(error)),
  }),
})
