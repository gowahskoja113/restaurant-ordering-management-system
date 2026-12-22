import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router/dom'
import { Toaster } from 'sonner'
import { ConfirmHost } from './components/ConfirmHost.tsx'
import './index.css'
import { queryClient } from './lib/queryClient.ts'
import { router } from './router.ts'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
      <ConfirmHost />
      <Toaster position="top-center" richColors closeButton duration={3000} visibleToasts={2} />
    </QueryClientProvider>
  </StrictMode>,
)
