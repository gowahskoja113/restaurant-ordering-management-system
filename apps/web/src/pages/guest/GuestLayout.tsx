import type { EventType, GuestSession } from '@restaurant/shared'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { BookOpen, ReceiptText, ShoppingBasket } from 'lucide-react'
import { useEffect } from 'react'
import { Navigate, NavLink, Outlet, useParams } from 'react-router'
import { toast } from 'sonner'
import { LoadError, Loading } from '../../components/Feedback.tsx'
import { api, getErrorStatus } from '../../lib/api.ts'
import { useRealtime } from '../../lib/useRealtime.ts'
import { cartCount, useCart, useCartStore } from '../../stores/cart.ts'
import { useGuestStore } from '../../stores/guest.ts'
import { SessionClosed } from './SessionClosed.tsx'
import type { GuestContext } from './useGuestSession.ts'

const GUEST_TOASTS: Partial<Record<EventType, string>> = {
  ORDER_CONFIRMED: 'Bếp đã nhận order của bạn',
  ORDER_READY: 'Món đã xong, nhân viên đang mang ra',
  ORDER_CANCELLED: 'Một order đã bị hủy',
  REQUEST_COMPLETED: 'Nhân viên đã nhận yêu cầu của bạn',
}

export function GuestLayout() {
  const { qrToken = '' } = useParams()
  const token = useGuestStore((state) => state.sessions[qrToken])
  if (!token) return <Navigate to={`/table/${qrToken}`} replace />
  return <ActiveSession key={token} qrToken={qrToken} token={token} />
}

function ActiveSession({ qrToken, token }: { qrToken: string; token: string }) {
  const queryClient = useQueryClient()
  const leave = useGuestStore((state) => state.leave)
  const cartKey = `guest:${token}`
  const count = cartCount(useCart(cartKey))
  const queryKey = ['guest', 'session', token]
  const session = useQuery({
    queryKey,
    queryFn: () => api.get<GuestSession>(`/guest/sessions/${token}`),
  })
  const refresh = () => void queryClient.invalidateQueries({ queryKey })
  const closed = session.data?.status === 'CLOSED'

  const connected = useRealtime({
    topics: closed ? [] : [`/topic/sessions/${token}`],
    onConnect: refresh,
    onMessage: (message) => {
      refresh()
      const text = GUEST_TOASTS[message.type]
      if (text) toast.info(text)
    },
  })

  useEffect(() => {
    if (closed) useCartStore.getState().clear(cartKey)
  }, [closed, cartKey])

  if (session.isPending) return <Loading />
  if (!session.data) {
    if (getErrorStatus(session.error) === 404) return <ForgetSession onForget={() => leave(qrToken)} />
    return <LoadError error={session.error} onRetry={refresh} />
  }
  if (closed) return <SessionClosed session={session.data} onRestart={() => leave(qrToken)} />

  const activeOrders = session.data.orders.filter((order) =>
    ['PENDING', 'CONFIRMED', 'PREPARING', 'READY'].includes(order.status),
  ).length
  const tabs = [
    { to: 'menu', label: 'Menu', icon: BookOpen, count: 0 },
    { to: 'cart', label: 'Giỏ hàng', icon: ShoppingBasket, count },
    { to: 'orders', label: 'Order', icon: ReceiptText, count: activeOrders },
  ]

  return (
    <div className="mx-auto max-w-2xl pb-24">
      <header className="flex items-center justify-between px-4 pt-4">
        <p className="text-xl font-bold">Bàn {session.data.tableNumber}</p>
        {!connected && <p className="text-sm text-muted">Đang kết nối lại</p>}
      </header>
      <main className="px-4">
        <Outlet context={{ qrToken, session: session.data, cartKey, refresh } satisfies GuestContext} />
      </main>
      <nav
        className="fixed inset-x-0 bottom-0 z-20 border-t border-line bg-white pb-[env(safe-area-inset-bottom)]"
        aria-label="Chính"
      >
        <div className="mx-auto grid max-w-2xl grid-cols-3">
          {tabs.map(({ to, label, icon: Icon, count: badge }) => (
            <NavLink
              key={to}
              to={to}
              className="flex min-h-16 flex-col items-center justify-center gap-1 text-xs font-semibold text-muted aria-[current=page]:text-leaf-700"
            >
              <span className="relative">
                <Icon className="size-6" aria-hidden />
                {badge > 0 && (
                  <span className="absolute -top-1.5 left-4 grid h-5 min-w-5 place-items-center rounded-full bg-chili-600 px-1 text-xs text-white tabular-nums">
                    {badge}
                  </span>
                )}
              </span>
              {label}
            </NavLink>
          ))}
        </div>
      </nav>
    </div>
  )
}

/** Lượt đã lưu trên máy không còn tồn tại trên server: quên đi để quay về trang chào. */
function ForgetSession({ onForget }: { onForget: () => void }) {
  useEffect(onForget)
  return <Loading />
}
