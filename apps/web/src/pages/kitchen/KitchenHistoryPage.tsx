import type { Order, Page } from '@restaurant/shared'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { OrderCard } from '../../components/OrderCard.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { api } from '../../lib/api.ts'

export function KitchenHistoryPage() {
  const [page, setPage] = useState(0)
  const orders = useQuery({
    queryKey: ['orders', 'kitchen-history', page],
    queryFn: () =>
      api.get<Page<Order>>('/orders', { status: ['READY', 'SERVED', 'COMPLETED'], page, size: 20 }),
    placeholderData: keepPreviousData,
  })
  return (
    <>
      <PageHeader title="Order đã hoàn thành" />
      <QueryView query={orders}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty title="Hôm nay chưa hoàn thành order nào" />
          ) : (
            <>
              <div className="grid items-start gap-3 md:grid-cols-2 xl:grid-cols-3">
                {data.content.map((order) => (
                  <OrderCard key={order.id} order={order} showTable />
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
