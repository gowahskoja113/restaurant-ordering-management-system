import type { DiningTable, Page, Order } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Badge } from '../../components/Badge.tsx'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { PendingRequests } from '../../components/PendingRequests.tsx'
import { api } from '../../lib/api.ts'
import { formatElapsed, minutesSince } from '../../lib/format.ts'
import { TABLE_STATUS } from '../../lib/labels.ts'
import { useItemStatusMutation } from '../../lib/orders.ts'
import { useNow } from '../../lib/useNow.ts'

const ACCENT: Record<DiningTable['status'], string> = {
  AVAILABLE: 'border-line bg-white',
  OCCUPIED: 'border-leaf-600/40 bg-leaf-50',
  ORDERING: 'border-amber-400 bg-amber-50',
  FOOD_PREPARING: 'border-sky-300 bg-sky-50',
  FOOD_READY: 'border-leaf-700 bg-leaf-100',
  PAYMENT_REQUESTED: 'border-chili-600 bg-chili-50',
}

export function FloorPage() {
  const now = useNow()
  const tables = useQuery({ queryKey: ['tables'], queryFn: () => api.get<DiningTable[]>('/tables') })

  return (
    <>
      <PageHeader title="Sơ đồ bàn" />
      <div className="grid items-start gap-6 xl:grid-cols-[1fr_22rem]">
        <QueryView query={tables}>
          {(items) =>
            items.length === 0 ? (
              <Empty title="Chưa có bàn nào">Quản trị viên cần tạo bàn trước.</Empty>
            ) : (
              <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
                {items.map((table) => (
                  <li key={table.id}>
                    <Link
                      to={`/waiter/tables/${table.id}`}
                      className={`flex min-h-32 flex-col justify-between rounded-xl border-2 p-3 transition-shadow hover:shadow-md ${ACCENT[table.status]}`}
                    >
                      <span>
                        <span className="block text-2xl font-bold">{table.tableNumber}</span>
                        <span className="text-sm text-muted">
                          {table.capacity} chỗ
                          {table.sessionStartedAt &&
                            `, khách vào ${formatElapsed(minutesSince(table.sessionStartedAt, now))}`}
                        </span>
                      </span>
                      <span>
                        <Badge tone={TABLE_STATUS[table.status].tone}>{TABLE_STATUS[table.status].text}</Badge>
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            )
          }
        </QueryView>
        <div className="space-y-6 max-xl:order-first">
          <ReadyItems />
          <section>
            <h2 className="mb-2 text-lg font-bold">Khách đang gọi</h2>
            <PendingRequests />
          </section>
        </div>
      </div>
    </>
  )
}

/** Món bếp đã xong, chờ mang ra. */
function ReadyItems() {
  const serve = useItemStatusMutation()
  const orders = useQuery({
    queryKey: ['orders', 'to-serve'],
    queryFn: () =>
      api.get<Page<Order>>('/orders', { status: ['PREPARING', 'READY'], active: true, newestFirst: false, size: 100 }),
  })
  return (
    <section>
      <h2 className="mb-2 text-lg font-bold">Món chờ mang ra</h2>
      <QueryView query={orders}>
        {({ content }) => {
          const ready = content.flatMap((order) =>
            order.items.filter((item) => item.status === 'READY').map((item) => ({ order, item })),
          )
          if (ready.length === 0) return <p className="text-sm text-muted">Chưa có món nào xong.</p>
          return (
            <ul className="divide-y divide-line rounded-xl border border-line bg-white px-4">
              {ready.map(({ order, item }) => (
                <li key={item.id} className="flex items-center justify-between gap-3 py-3">
                  <div className="min-w-0">
                    <p className="font-semibold">
                      {item.quantity}x {item.foodName}
                    </p>
                    <p className="text-sm text-muted">Bàn {order.tableNumber}</p>
                  </div>
                  <Button
                    size="sm"
                    loading={serve.isPending && serve.variables.itemId === item.id}
                    onClick={() => serve.mutate({ orderId: order.id, itemId: item.id, status: 'SERVED' })}
                  >
                    Đã phục vụ
                  </Button>
                </li>
              ))}
            </ul>
          )
        }}
      </QueryView>
    </section>
  )
}
