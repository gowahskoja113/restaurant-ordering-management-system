import { create } from 'zustand'
import { persist } from 'zustand/middleware'

interface GuestState {
  /** qrToken của bàn -> sessionToken của lượt đang ngồi */
  sessions: Record<string, string>
  /** Bàn vào gần nhất, để quay lại sau khi thanh toán trên trang PayOS */
  lastQrToken: string | null
  enter: (qrToken: string, sessionToken: string) => void
  leave: (qrToken: string) => void
}

export const useGuestStore = create<GuestState>()(
  persist(
    (set) => ({
      sessions: {},
      lastQrToken: null,
      enter: (qrToken, sessionToken) =>
        set((state) => ({ sessions: { ...state.sessions, [qrToken]: sessionToken }, lastQrToken: qrToken })),
      leave: (qrToken) =>
        set((state) => {
          const { [qrToken]: _, ...sessions } = state.sessions
          return { sessions }
        }),
    }),
    { name: 'roms-guest' },
  ),
)
