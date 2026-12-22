import type { RoleName, User } from '@restaurant/shared'
import { create } from 'zustand'
import { persist } from 'zustand/middleware'

interface AuthState {
  token: string | null
  user: User | null
  setSession: (token: string, user: User) => void
  clear: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      user: null,
      setSession: (token, user) => set({ token, user }),
      clear: () => set({ token: null, user: null }),
    }),
    { name: 'roms-auth' },
  ),
)

export function homePath(roles: RoleName[]) {
  if (roles.includes('ADMIN')) return '/admin'
  if (roles.includes('WAITER')) return '/waiter'
  return '/kitchen'
}
