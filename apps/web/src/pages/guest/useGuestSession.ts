import type { GuestSession } from '@restaurant/shared'
import { useOutletContext } from 'react-router'

export interface GuestContext {
  qrToken: string
  session: GuestSession
  cartKey: string
  refresh: () => void
}

export const useGuestSession = () => useOutletContext<GuestContext>()
