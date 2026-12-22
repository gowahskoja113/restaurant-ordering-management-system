import type { DiningTable, Order } from '@restaurant/shared'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft } from 'lucide-react'
import { useRef } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { CartPanel } from '../../components/CartPanel.tsx'
import { MenuBrowser } from '../../components/MenuBrowser.tsx'
import { api } from '../../lib/api.ts'
import { formatMoney } from '../../lib/format.ts'
import { useInvalidateLive } from '../../lib/orders.ts'
import { cartCount, cartTotal, toOrderItems, useCart, useCartStore } from '../../stores/cart.ts'

export function StaffOrderPage() {
  const { tableId = '' } = useParams()
  const cartKey = `table:${tableId}`
  const cart = useCart(cartKey)
  const cartRef = useRef<HTMLElement>(null)
  const clear = useCartStore((state) => state.clear)
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const invalidate = useInvalidateLive()
  const table = useQuery({
    queryKey: ['tables', tableId],
    queryFn: () => api.get<DiningTable>(`/tables/${tableId}`),
  })
  const order = useMutation({
    mutationFn: () =>
      api.post<Order>('/orders', {
        tableId: Number(tableId),
        clientRequestId: cart.requestId,
        note: cart.note || null,
        items: toOrderItems(cart),
      }),
    onSuccess: (created) => {
      clear(cartKey)
      void invalidate()
      toast.success(`Đã gửi order #${created.orderCode} tới bếp`)
      void navigate(`/waiter/tables/${tableId}`)
    },
    onError: () => void queryClient.invalidateQueries({ queryKey: ['menu'] }),
  })

  return (
    <>
      <div className="mb-2 flex items-center gap-3">
        <Link
          to={`/waiter/tables/${tableId}`}
          aria-label="Về trang bàn"
          className="grid size-11 place-items-center rounded-lg border border-line bg-white hover:bg-leaf-50"
        >
          <ArrowLeft className="size-5" aria-hidden />
        </Link>
        <h1 className="text-2xl font-bold">Gọi món cho bàn {table.data?.tableNumber}</h1>
      </div>
      <div className="grid items-start gap-6 lg:grid-cols-[1fr_22rem]">
        <div className="min-w-0 px-4 max-lg:px-0 [&_.sticky]:top-14 max-lg:[&_.sticky]:mx-0 max-lg:[&_.sticky]:px-0">
          <MenuBrowser cartKey={cartKey} />
        </div>
        <section
          ref={cartRef}
          className="scroll-mt-20 rounded-xl border border-line bg-white p-4 lg:sticky lg:top-20 lg:max-h-[calc(100dvh-6rem)] lg:overflow-y-auto"
          aria-label="Giỏ hàng"
        >
          <h2 className="text-lg font-bold">Món đã chọn</h2>
          <CartPanel
            cartKey={cartKey}
            submitLabel="Gửi order tới bếp"
            submitting={order.isPending}
            onSubmit={() => order.mutate()}
          />
        </section>
      </div>
      {/* Màn hình hẹp: giỏ nằm dưới menu dài, cần lối đi nhanh tới đó */}
      {cartCount(cart) > 0 && (
        <button
          type="button"
          onClick={() => cartRef.current?.scrollIntoView({ behavior: 'smooth' })}
          className="sticky bottom-4 z-10 mt-4 flex min-h-13 w-full items-center justify-between rounded-xl bg-leaf-700 px-5 font-semibold text-white shadow-lg lg:hidden"
        >
          <span>Xem món đã chọn ({cartCount(cart)})</span>
          <span className="tabular-nums">{formatMoney(cartTotal(cart))}</span>
        </button>
      )}
    </>
  )
}
