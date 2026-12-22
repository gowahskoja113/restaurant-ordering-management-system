import type { Order } from '@restaurant/shared'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { toast } from 'sonner'
import { CartPanel } from '../../components/CartPanel.tsx'
import { api, getErrorStatus } from '../../lib/api.ts'
import { toOrderItems, useCart, useCartStore } from '../../stores/cart.ts'
import { useGuestSession } from './useGuestSession.ts'

export function GuestCartPage() {
  const { session, cartKey, refresh } = useGuestSession()
  const cart = useCart(cartKey)
  const clear = useCartStore((state) => state.clear)
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const order = useMutation({
    mutationFn: () =>
      api.post<Order>('/guest/orders', {
        sessionToken: session.sessionToken,
        clientRequestId: cart.requestId,
        note: cart.note || null,
        items: toOrderItems(cart),
      }),
    onSuccess: (created) => {
      clear(cartKey)
      refresh()
      toast.success(`Đã gửi order #${created.orderCode} tới bếp`)
      void navigate('../orders')
    },
    onError: (error) => {
      // Có món vừa hết hoặc lượt đã đóng: tải lại để khách thấy trạng thái mới
      if (getErrorStatus(error) === 409) {
        void queryClient.invalidateQueries({ queryKey: ['menu'] })
        refresh()
      }
    },
  })

  return (
    <div className="pt-4">
      <h1 className="text-2xl font-bold">Giỏ hàng</h1>
      <CartPanel
        cartKey={cartKey}
        submitLabel="Gửi order tới bếp"
        submitting={order.isPending}
        onSubmit={() => order.mutate()}
        emptyAction={
          <Link to="../menu" className="font-semibold text-leaf-700 underline">
            Xem menu
          </Link>
        }
      />
    </div>
  )
}
