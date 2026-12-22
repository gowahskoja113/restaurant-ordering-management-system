import type { Order, OrderStatus, Page } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { Check } from 'lucide-react'
import { Button } from '../../components/Button.tsx'
import { QueryView } from '../../components/Feedback.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { api } from '../../lib/api.ts'
import { formatElapsed, formatTime, minutesSince } from '../../lib/format.ts'
import { useItemStatusMutation, useOrderStatusMutation } from '../../lib/orders.ts'
import { useNow } from '../../lib/useNow.ts'

/** Quá số phút này mà chưa xong thì tô nổi để bếp ưu tiên. */
const LATE_MINUTES = 15

const COLUMNS: { title: string; statuses: OrderStatus[]; empty: string }[] = [
  { title: 'Chờ nhận', statuses: ['PENDING'], empty: 'Không có order mới.' },
  { title: 'Đã nhận', statuses: ['CONFIRMED'], empty: 'Order vừa nhận sẽ nằm ở đây.' },
  { title: 'Đang làm', statuses: ['PREPARING'], empty: 'Chưa làm order nào.' },
  { title: 'Đã xong', statuses: ['READY'], empty: 'Order xong sẽ chờ waiter mang ra.' },
]

export function KitchenBoardPage() {
  const now = useNow()
  const orders = useQuery({
    queryKey: ['orders', 'kitchen'],
    queryFn: () =>
      api.get<Page<Order>>('/orders', {
        status: ['PENDING', 'CONFIRMED', 'PREPARING', 'READY'],
        active: true,
        newestFirst: false,
        size: 100,
      }),
  })
  return (
    <>
      <PageHeader title="Bảng bếp" />
      <QueryView query={orders}>
        {({ content }) => (
          <div className="grid items-start gap-4 md:grid-cols-2 2xl:grid-cols-4">
            {COLUMNS.map((column) => {
              const items = content.filter((order) => column.statuses.includes(order.status))
              return (
                <section key={column.title} className="rounded-xl bg-leaf-100/50 p-3">
                  <h2 className="mb-3 flex items-center justify-between px-1 font-bold">
                    {column.title}
                    <span className="text-lg tabular-nums">{items.length}</span>
                  </h2>
                  <div className="space-y-3">
                    {items.map((order) => (
                      <Ticket key={order.id} order={order} now={now} />
                    ))}
                    {items.length === 0 && <p className="px-1 pb-2 text-sm text-muted">{column.empty}</p>}
                  </div>
                </section>
              )
            })}
          </div>
        )}
      </QueryView>
    </>
  )
}

function Ticket({ order, now }: { order: Order; now: number }) {
  const change = useOrderStatusMutation()
  const markItem = useItemStatusMutation()
  const minutes = minutesSince(order.createdAt, now)
  const late = minutes >= LATE_MINUTES && order.status !== 'READY'
  const cooking = order.status === 'PREPARING'
  const next: Partial<Record<OrderStatus, { status: OrderStatus; label: string }>> = {
    PENDING: { status: 'CONFIRMED', label: 'Nhận order' },
    CONFIRMED: { status: 'PREPARING', label: 'Bắt đầu làm' },
    PREPARING: { status: 'READY', label: 'Xong tất cả' },
  }
  const action = next[order.status]

  return (
    <article className={`rounded-lg border-2 bg-white p-4 ${late ? 'border-chili-600' : 'border-transparent'}`}>
      <header className="flex items-start justify-between gap-2">
        <div>
          <h3 className="text-2xl font-bold">Bàn {order.tableNumber}</h3>
          <p className="text-sm text-muted">Order #{order.orderCode}</p>
        </div>
        <p className={`text-right text-sm font-semibold ${late ? 'text-chili-700' : ''}`}>
          {formatElapsed(minutes)}
          <span className="block font-normal text-muted">{formatTime(order.createdAt)}</span>
        </p>
      </header>
      <ul className="mt-3 divide-y divide-line">
        {order.items.map((item) => {
          const done = item.status === 'READY' || item.status === 'SERVED'
          return (
            <li key={item.id} className="flex items-center gap-3 py-2">
              <span className="w-9 shrink-0 text-xl font-bold tabular-nums">{item.quantity}x</span>
              <div className="min-w-0 flex-1">
                <p className={`text-base font-semibold ${done && cooking ? 'text-muted line-through' : ''}`}>
                  {item.foodName}
                </p>
                {item.note && <p className="font-medium text-chili-700">{item.note}</p>}
              </div>
              {cooking && !done && order.items.length > 1 && (
                <button
                  type="button"
                  aria-label={`Xong ${item.foodName}`}
                  title="Xong món này"
                  disabled={markItem.isPending}
                  onClick={() => markItem.mutate({ orderId: order.id, itemId: item.id, status: 'READY' })}
                  className="grid size-11 shrink-0 place-items-center rounded-lg border border-line hover:bg-leaf-50 disabled:opacity-50"
                >
                  <Check className="size-5" aria-hidden />
                </button>
              )}
            </li>
          )
        })}
      </ul>
      {order.note && <p className="mt-2 rounded-lg bg-amber-100 px-3 py-2 font-medium">{order.note}</p>}
      {action && (
        <Button
          size="lg"
          className="mt-3 w-full"
          loading={change.isPending}
          onClick={() => change.mutate({ id: order.id, status: action.status })}
        >
          {action.label}
        </Button>
      )}
    </article>
  )
}
