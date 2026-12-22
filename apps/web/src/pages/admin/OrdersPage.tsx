import type { Order, OrderStatus, Page } from '@restaurant/shared'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Badge } from '../../components/Badge.tsx'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { Modal } from '../../components/Modal.tsx'
import { OrderCard } from '../../components/OrderCard.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { StaffOrderActions } from '../../components/StaffOrderActions.tsx'
import { Table } from '../../components/Table.tsx'
import { api } from '../../lib/api.ts'
import { formatDateTime, formatMoney } from '../../lib/format.ts'
import { ORDER_STATUS } from '../../lib/labels.ts'
import { useDebounced } from '../../lib/useDebounced.ts'

const NO_FILTER = { code: '', status: '', from: '', to: '' }

export function OrdersPage() {
  const [filter, setFilter] = useState(NO_FILTER)
  const [page, setPage] = useState(0)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const applied = useDebounced(filter)

  const change = (part: Partial<typeof NO_FILTER>) => {
    setFilter({ ...filter, ...part })
    setPage(0)
  }
  const orders = useQuery({
    queryKey: ['orders', 'admin', applied, page],
    queryFn: () =>
      api.get<Page<Order>>('/orders', {
        code: applied.code || undefined,
        status: applied.status || undefined,
        from: applied.from || undefined,
        to: applied.to || undefined,
        page,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  })
  const selected = orders.data?.content.find((order) => order.id === selectedId)

  return (
    <>
      <PageHeader title="Order" />
      <div className="mb-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <label className="text-sm font-medium">
          Mã order
          <input
            className="field mt-1"
            inputMode="numeric"
            placeholder="Ví dụ 1001"
            value={filter.code}
            onChange={(event) => change({ code: event.target.value.replace(/\D/g, '').slice(0, 15) })}
          />
        </label>
        <label className="text-sm font-medium">
          Trạng thái
          <select
            className="field mt-1"
            value={filter.status}
            onChange={(event) => change({ status: event.target.value })}
          >
            <option value="">Tất cả</option>
            {(Object.keys(ORDER_STATUS) as OrderStatus[]).map((status) => (
              <option key={status} value={status}>
                {ORDER_STATUS[status].text}
              </option>
            ))}
          </select>
        </label>
        <label className="text-sm font-medium">
          Từ ngày
          <input
            type="date"
            className="field mt-1"
            value={filter.from}
            onChange={(event) => change({ from: event.target.value })}
          />
        </label>
        <label className="text-sm font-medium">
          Đến ngày
          <input
            type="date"
            className="field mt-1"
            value={filter.to}
            onChange={(event) => change({ to: event.target.value })}
          />
        </label>
      </div>
      <QueryView query={orders}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty title="Không có order nào khớp bộ lọc" />
          ) : (
            <>
              <Table head={['Mã', 'Bàn', 'Thời gian', 'Người đặt', 'Trạng thái', 'Tổng tiền', '']}>
                {data.content.map((order) => (
                  <tr key={order.id}>
                    <td className="font-semibold">#{order.orderCode}</td>
                    <td>{order.tableNumber}</td>
                    <td className="whitespace-nowrap">{formatDateTime(order.createdAt)}</td>
                    <td>{order.createdByName ?? 'Khách'}</td>
                    <td>
                      <Badge tone={ORDER_STATUS[order.status].tone}>{ORDER_STATUS[order.status].text}</Badge>
                    </td>
                    <td className="tabular-nums">{formatMoney(order.totalAmount)}</td>
                    <td className="text-right">
                      <Button size="sm" variant="ghost" onClick={() => setSelectedId(order.id)}>
                        Xem
                      </Button>
                    </td>
                  </tr>
                ))}
              </Table>
              <Pagination data={data} onChange={setPage} />
            </>
          )
        }
      </QueryView>
      {selected && (
        <Modal title="Chi tiết order" onClose={() => setSelectedId(null)}>
          <OrderCard order={selected} showTable actions={<StaffOrderActions order={selected} />} />
        </Modal>
      )}
    </>
  )
}
