import type { LoginResponse } from '@restaurant/shared'
import { useMutation } from '@tanstack/react-query'
import { Navigate, useNavigate } from 'react-router'
import { Button } from '../components/Button.tsx'
import { api } from '../lib/api.ts'
import { queryClient } from '../lib/queryClient.ts'
import { homePath, useAuthStore } from '../stores/auth.ts'

export function LoginPage() {
  const navigate = useNavigate()
  const { user, setSession } = useAuthStore()
  const login = useMutation({
    mutationFn: (form: FormData) => api.post<LoginResponse>('/auth/login', Object.fromEntries(form)),
    onSuccess: ({ accessToken, user: account }) => {
      queryClient.clear()
      setSession(accessToken, account)
      void navigate(homePath(account.roles), { replace: true })
    },
  })

  if (user) return <Navigate to={homePath(user.roles)} replace />

  return (
    <main className="grid min-h-dvh place-items-center p-6">
      <form
        className="w-full max-w-sm rounded-2xl border border-line bg-white p-6"
        onSubmit={(event) => {
          event.preventDefault()
          login.mutate(new FormData(event.currentTarget))
        }}
      >
        <img src="/favicon.svg" alt="" className="size-12" />
        <h1 className="mt-4 text-2xl font-bold">Đăng nhập nhân viên</h1>
        <label className="mt-6 block text-sm font-medium">
          Tên đăng nhập
          <input name="username" className="field mt-1.5" autoComplete="username" autoFocus required />
        </label>
        <label className="mt-4 block text-sm font-medium">
          Mật khẩu
          <input
            name="password"
            type="password"
            className="field mt-1.5"
            autoComplete="current-password"
            required
          />
        </label>
        <Button type="submit" size="lg" className="mt-6 w-full" loading={login.isPending}>
          Đăng nhập
        </Button>
      </form>
    </main>
  )
}
