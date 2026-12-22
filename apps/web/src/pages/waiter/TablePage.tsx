import type { Bill, DiningTable, Order, Page, Payment, PaymentMethod } from '@restaurant/shared'
import { useMutation, useQuery } from '@tanstack/react-query'
import { ArrowLeft, Banknote, Plus, QrCode } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { Badge } from '../../components/Badge.tsx'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { OnlinePayment } from '../../components/OnlinePayment.tsx'
import { OrderCard } from '../../components/OrderCard.tsx'
import { StaffOrderActions } from '../../components/StaffOrderActions.tsx'
import { api } from '../../lib/api.ts'
import { formatMoney } from '../../lib/format.ts'
import { TABLE_STATUS } from '../../lib/labels.ts'
import { useInvalidateLive, useItemStatusMutation } from '../../lib/orders.ts'
import { askConfirm } from '../../stores/confirm.ts'

export function TablePage() {
  const { tableId = '' } = useParams()
  const table = useQuery({
    queryKey: ['tables', tableId],
    queryFn: () => api.get<DiningTable>(`/tables/${tableId}`),
  })

  return (
    <QueryView query={table}>
      {(data) => (
        <>
          <div className="mb-5 flex flex-wrap items-center gap-3">
            <Link
              to="/waiter"
              aria-label="Về sơ đồ bàn"
              className="grid size-11 place-items-center rounded-lg border border-line bg-white hover:bg-leaf-50"
            >
              <ArrowLeft className="size-5" aria-hidden />
            </Link>
            <h1 className="text-2xl font-bold">Bàn {data.tableNumber}</h1>
            <Badge tone={TABLE_STATUS[data.status].tone}>{TABLE_STATUS[data.status].text}</Badge>
            <Link
              to="order"
              className="ml-auto inline-flex min-h-11 items-center gap-2 rounded-lg bg-leaf-700 px-4 text-sm font-semibold text-white hover:bg-leaf-800"
            >
              <Plus className="size-4" aria-hidden />
              Gọi món giúp khách
            </Link>
          </div>
          {data.sessionStartedAt ? (
            <ActiveTable table={data} />
          ) : (
            <Empty title="Bàn đang trống">Lượt mới sẽ mở khi khách quét QR hoặc khi bạn gọi món giúp.</Empty>
          )}
        </>
      )}
    </QueryView>
  )
}

function ActiveTable({ table }: { table: DiningTable }) {
  const serve = useItemStatusMutation()
  // Gồm cả order đã hủy, để waiter giải thích được khi khách hỏi
  const orders = useQuery({
    queryKey: ['orders', 'table', table.id],
    queryFn: () => api.get<Page<Order>>('/orders', { tableId: table.id, active: true, size: 100 }),
  })
  return (
    <div className="grid items-start gap-6 lg:grid-cols-[1fr_22rem]">
      <QueryView query={orders}>
        {({ content }) =>
          content.length === 0 ? (
            <Empty title="Bàn chưa gọi món nào" />
          ) : (
            <div className="space-y-3">
              {content.map((order) => (
                <OrderCard
                  key={order.id}
                  order={order}
                  actions={<StaffOrderActions order={order} />}
                  itemAction={(item) =>
                    item.status === 'READY' && (
                      <Button
                        size="sm"
                        variant="secondary"
                        loading={serve.isPending && serve.variables.itemId === item.id}
                        onClick={() => serve.mutate({ orderId: order.id, itemId: item.id, status: 'SERVED' })}
                      >
                        Đã phục vụ
                      </Button>
                    )
                  }
                />
              ))}
            </div>
          )
        }
      </QueryView>
      <BillPanel tableId={table.id} />
    </div>
  )
}

function BillPanel({ tableId }: { tableId: number }) {
  const navigate = useNavigate()
  const invalidate = useInvalidateLive()
  const bill = useQuery({
    queryKey: ['bill', tableId],
    queryFn: () => api.get<Bill>(`/tables/${tableId}/bill`),
  })
  const create = useMutation({
    mutationFn: (method: PaymentMethod) => api.post<Payment>('/payments', { tableId, method }),
    onSettled: invalidate,
  })
  const confirm = useMutation({
    mutationFn: (id: number) => api.post<Payment>(`/payments/${id}/confirm`),
    onSuccess: (payment) => {
      toast.success(`Bàn ${payment.tableNumber} đã thanh toán ${formatMoney(payment.amount)}`)
      void navigate('/waiter')
    },
    onSettled: invalidate,
  })
  const cancel = useMutation({
    mutationFn: (id: number) => api.post<Payment>(`/payments/${id}/cancel`),
    onSettled: invalidate,
  })
  const sync = useMutation({
    mutationFn: (id: number) => api.post<Payment>(`/payments/${id}/sync`),
    onSuccess: (payment) => {
      if (payment.status === 'PENDING') toast.info('PayOS chưa nhận được tiền')
      if (payment.status === 'PAID') toast.success(`Bàn ${payment.tableNumber} đã thanh toán`)
    },
    onSettled: invalidate,
  })
  const closeSession = useMutation({
    mutationFn: () => api.post(`/tables/${tableId}/close-session`),
    onSettled: invalidate,
  })

  const takeCash = async (amount: number, pending: Payment | null) => {
    const accepted = await askConfirm({
      title: `Đã nhận đủ ${formatMoney(amount)} tiền mặt?`,
      description: 'Order sẽ được hoàn tất và bàn trở về trạng thái trống.',
      confirmLabel: 'Đã nhận đủ tiền',
    })
    if (accepted === null) return
    const payment = pending ?? (await create.mutateAsync('CASH').catch(() => null))
    if (payment) confirm.mutate(payment.id)
  }

  return (
    <section className="rounded-xl border border-line bg-white p-4 lg:sticky lg:top-20" aria-label="Hóa đơn">
      <h2 className="text-lg font-bold">Hóa đơn</h2>
      <QueryView query={bill}>
        {(data) => {
          const pending = data.pendingPayment
          if (data.orders.length === 0) {
            return (
              <>
                <p className="mt-2 text-sm text-muted">Chưa có gì để thanh toán.</p>
                <Button
                  variant="secondary"
                  className="mt-4 w-full"
                  loading={closeSession.isPending}
                  onClick={() => closeSession.mutate()}
                >
                  Khách đã rời bàn
                </Button>
              </>
            )
          }
          return (
            <>
              <ul className="mt-3 space-y-1.5 text-sm">
                {data.orders
                  .flatMap((order) => order.items)
                  .map((item) => (
                    <li key={item.id} className="flex justify-between gap-3">
                      <span>
                        {item.quantity}x {item.foodName}
                      </span>
                      <span className="tabular-nums">{formatMoney(item.lineTotal)}</span>
                    </li>
                  ))}
              </ul>
              <p className="mt-3 flex items-baseline justify-between border-t border-line pt-3">
                <span>Tổng cộng</span>
                <span className="text-2xl font-bold tabular-nums">{formatMoney(data.totalAmount)}</span>
              </p>
              {pending?.method === 'PAYOS' ? (
                <div className="mt-4 space-y-3">
                  <OnlinePayment payment={pending} />
                  <Button className="w-full" loading={sync.isPending} onClick={() => sync.mutate(pending.id)}>
                    Kiểm tra đã nhận tiền
                  </Button>
                </div>
              ) : (
                <div className="mt-4 grid gap-2">
                  <Button
                    disabled={!data.payable}
                    loading={confirm.isPending || (create.isPending && create.variables === 'CASH')}
                    onClick={() => void takeCash(data.totalAmount, pending)}
                  >
                    <Banknote className="size-4" aria-hidden />
                    Thu tiền mặt
                  </Button>
                  {data.onlinePaymentEnabled && !pending && (
                    <Button
                      variant="secondary"
                      disabled={!data.payable}
                      loading={create.isPending && create.variables === 'PAYOS'}
                      onClick={() => create.mutate('PAYOS')}
                    >
                      <QrCode className="size-4" aria-hidden />
                      Chuyển khoản QR
                    </Button>
                  )}
                  {!data.payable && (
                    <p className="text-sm text-muted">Thanh toán được khi mọi món đã phục vụ.</p>
                  )}
                </div>
              )}
              {pending && (
                <Button
                  variant="ghost"
                  className="mt-2 w-full"
                  loading={cancel.isPending}
                  onClick={() => cancel.mutate(pending.id)}
                >
                  Hủy thanh toán này
                </Button>
              )}
            </>
          )
        }}
      </QueryView>
    </section>
  )
}
