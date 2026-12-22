import type { Order } from '@restaurant/shared'
import { canCancel, useOrderStatusMutation } from '../lib/orders.ts'
import { askConfirm } from '../stores/confirm.ts'
import { Button } from './Button.tsx'

/** Thao tác của waiter/admin trên một order. */
export function StaffOrderActions({ order }: { order: Order }) {
  const change = useOrderStatusMutation()

  const cancel = async () => {
    const reason = await askConfirm({
      title: `Hủy order #${order.orderCode}?`,
      description: 'Bếp và khách sẽ nhận được thông báo.',
      inputLabel: 'Lý do (không bắt buộc)',
      confirmLabel: 'Hủy order',
      danger: true,
    })
    if (reason !== null) change.mutate({ id: order.id, status: 'CANCELLED', reason })
  }

  if (order.status === 'READY') {
    return (
      <Button size="sm" loading={change.isPending} onClick={() => change.mutate({ id: order.id, status: 'SERVED' })}>
        Đã phục vụ tất cả
      </Button>
    )
  }
  if (canCancel(order)) {
    return (
      <Button size="sm" variant="secondary" loading={change.isPending} onClick={() => void cancel()}>
        Hủy order
      </Button>
    )
  }
  return null
}
