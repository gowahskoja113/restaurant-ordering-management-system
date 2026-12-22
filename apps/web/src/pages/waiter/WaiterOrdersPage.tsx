import type { Order, OrderStatus, Page } from '@restaurant/shared'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { OrderCard } from '../../components/OrderCard.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { StaffOrderActions } from '../../components/StaffOrderActions.tsx'
import { api } from '../../lib/api.ts'

const FILTERS: { label: string; status?: OrderStatus[] }[] = [
  { label: 'Tất cả' },
  { label: 'Chờ bếp', status: ['PENDING'] },
  { label: 'Đang làm', status: ['CONFIRMED', 'PREPARING'] },
  { label: 'Đã xong', status: ['READY'] },
  { label: 'Đã phục vụ', status: ['SERVED', 'COMPLETED'] },
  { label: 'Đã hủy', status: ['CANCELLED'] },
]

export function WaiterOrdersPage() {
  const [filter, setFilter] = useState(FILTERS[0])
  const [page, setPage] = useState(0)
  const orders = useQuery({
    queryKey: ['orders', 'waiter', filter.label, page],
    queryFn: () => api.get<Page<Order>>('/orders', { status: filter.status, page, size: 20 }),
    placeholderData: keepPreviousData,
  })
  return (
    <>
      <PageHeader title="Order trong ngày" />
      <div className="mb-4 flex gap-2 overflow-x-auto" role="group" aria-label="Lọc trạng thái">
        {FILTERS.map((item) => (
          <button
            key={item.label}
            type="button"
            aria-pressed={item === filter}
            onClick={() => {
              setFilter(item)
              setPage(0)
            }}
            className="min-h-10 shrink-0 rounded-full border border-line bg-white px-4 text-sm font-medium aria-pressed:border-leaf-700 aria-pressed:bg-leaf-700 aria-pressed:text-white"
          >
            {item.label}
          </button>
        ))}
      </div>
      <QueryView query={orders}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty title="Không có order nào" />
          ) : (
            <>
              <div className="grid items-start gap-3 md:grid-cols-2 xl:grid-cols-3">
                {data.content.map((order) => (
                  <OrderCard key={order.id} order={order} showTable actions={<StaffOrderActions order={order} />} />
                ))}
              </div>
              <Pagination data={data} onChange={setPage} />
            </>
          )
        }
      </QueryView>
    </>
  )
}
