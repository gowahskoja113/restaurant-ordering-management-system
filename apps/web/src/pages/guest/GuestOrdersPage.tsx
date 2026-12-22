import type { OrderStatus, Payment, RequestType } from '@restaurant/shared'
import { useMutation } from '@tanstack/react-query'
import { BellRing, HandCoins, LifeBuoy, QrCode } from 'lucide-react'
import { Link } from 'react-router'
import { toast } from 'sonner'
import { Button } from '../../components/Button.tsx'
import { Empty } from '../../components/Feedback.tsx'
import { OnlinePayment } from '../../components/OnlinePayment.tsx'
import { OrderCard } from '../../components/OrderCard.tsx'
import { api } from '../../lib/api.ts'
import { formatMoney } from '../../lib/format.ts'
import { useGuestSession } from './useGuestSession.ts'

const STEPS: { status: OrderStatus; label: string }[] = [
  { status: 'PENDING', label: 'Đã gửi' },
  { status: 'CONFIRMED', label: 'Bếp nhận' },
  { status: 'PREPARING', label: 'Đang làm' },
  { status: 'READY', label: 'Đã xong' },
  { status: 'SERVED', label: 'Đã ra bàn' },
]

export function GuestOrdersPage() {
  const { session, refresh } = useGuestSession()
  const request = useMutation({
    mutationFn: (type: RequestType) =>
      api.post('/guest/service-requests', { sessionToken: session.sessionToken, type }),
    onSuccess: () => {
      toast.success('Đã báo nhân viên, vui lòng chờ một chút')
      refresh()
    },
  })
  const pay = useMutation({
    mutationFn: () => api.post<Payment>('/guest/payments', { sessionToken: session.sessionToken }),
    onSuccess: refresh,
  })

  const billable = session.orders.filter((order) => order.status !== 'CANCELLED')
  const allServed = billable.length > 0 && billable.every((order) => order.status === 'SERVED')
  const requestButton = (type: RequestType, label: string, Icon: typeof BellRing, disabled = false) => {
    const pending = session.pendingRequests.includes(type)
    return (
      <Button
        variant="secondary"
        disabled={pending || disabled}
        loading={request.isPending && request.variables === type}
        onClick={() => request.mutate(type)}
      >
        <Icon className="size-4" aria-hidden />
        {pending ? 'Đã báo, đang chờ' : label}
      </Button>
    )
  }

  return (
    <div className="space-y-5 pt-4">
      <section className="grid grid-cols-2 gap-2" aria-label="Gọi nhân viên">
        {requestButton('CALL_WAITER', 'Gọi nhân viên', BellRing)}
        {requestButton('REQUEST_SUPPORT', 'Cần hỗ trợ', LifeBuoy)}
      </section>

      <section>
        <h1 className="text-2xl font-bold">Order của bàn</h1>
        {session.orders.length === 0 ? (
          <Empty title="Bàn chưa gọi món nào">
            <Link to="../menu" className="font-semibold text-leaf-700 underline">
              Xem menu
            </Link>
          </Empty>
        ) : (
          <div className="mt-3 space-y-3">
            {session.orders.toReversed().map((order) => (
              <div key={order.id}>
                <OrderCard order={order} />
                <OrderProgress status={order.status} />
              </div>
            ))}
          </div>
        )}
      </section>

      {billable.length > 0 && (
        <section className="rounded-xl border border-line bg-white p-4">
          <p className="flex items-baseline justify-between">
            <span className="text-muted">Tạm tính</span>
            <span className="text-2xl font-bold tabular-nums">{formatMoney(session.totalAmount)}</span>
          </p>
          {session.pendingPayment?.method === 'PAYOS' ? (
            <div className="mt-4">
              <OnlinePayment payment={session.pendingPayment} />
            </div>
          ) : session.pendingPayment ? (
            <p className="mt-3 text-sm text-muted">Nhân viên đang xử lý thanh toán cho bàn của bạn.</p>
          ) : (
            <div className="mt-4 grid gap-2">
              {session.onlinePaymentEnabled && (
                <Button disabled={!allServed} loading={pay.isPending} onClick={() => pay.mutate()}>
                  <QrCode className="size-4" aria-hidden />
                  Chuyển khoản bằng mã QR
                </Button>
              )}
              {requestButton('REQUEST_PAYMENT', 'Gọi nhân viên tính tiền', HandCoins)}
              {session.onlinePaymentEnabled && !allServed && (
                <p className="text-sm text-muted">Có thể chuyển khoản khi tất cả món đã được phục vụ.</p>
              )}
            </div>
          )}
        </section>
      )}
    </div>
  )
}

function OrderProgress({ status }: { status: OrderStatus }) {
  const current = STEPS.findIndex((step) => step.status === status)
  if (current < 0) return null
  return (
    <ol className="mt-2 grid grid-cols-5 gap-1" aria-label="Tiến độ">
      {STEPS.map((step, index) => (
        <li
          key={step.status}
          aria-current={index === current ? 'step' : undefined}
          className={`border-t-4 pt-1 text-center text-xs ${index <= current ? 'border-leaf-600 font-semibold' : 'border-line text-muted'}`}
        >
          {step.label}
        </li>
      ))}
    </ol>
  )
}
