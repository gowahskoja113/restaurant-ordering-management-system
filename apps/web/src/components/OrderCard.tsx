import type { Order, OrderItem } from '@restaurant/shared'
import type { ReactNode } from 'react'
import { formatMoney, formatTime } from '../lib/format.ts'
import { ITEM_STATUS, ORDER_STATUS } from '../lib/labels.ts'
import { Badge } from './Badge.tsx'

interface Props {
  order: Order
  showTable?: boolean
  itemAction?: (item: OrderItem) => ReactNode
  actions?: ReactNode
}

export function OrderCard({ order, showTable, itemAction, actions }: Props) {
  const status = ORDER_STATUS[order.status]
  // Trạng thái từng món chỉ đáng nói khi các món không giống nhau
  const mixed = new Set(order.items.map((item) => item.status)).size > 1

  return (
    <article className="rounded-xl border border-line bg-white p-4">
      <header className="flex items-start justify-between gap-3">
        <div>
          <h3 className="font-bold">
            {showTable ? `Bàn ${order.tableNumber}, order` : 'Order'} #{order.orderCode}
          </h3>
          <p className="text-sm text-muted">
            {formatTime(order.createdAt)}
            {order.createdByName && `, ${order.createdByName} đặt giúp`}
          </p>
        </div>
        <Badge tone={status.tone}>{status.text}</Badge>
      </header>
      <ul className="mt-3 space-y-2">
        {order.items.map((item) => (
          <li key={item.id} className="flex items-start gap-3 text-sm">
            <span className="w-7 shrink-0 font-bold tabular-nums">{item.quantity}x</span>
            <div className="min-w-0 flex-1">
              <p className="font-medium">{item.foodName}</p>
              {item.note && <p className="text-muted">{item.note}</p>}
              {mixed && <p className="text-xs font-semibold text-leaf-700">{ITEM_STATUS[item.status].text}</p>}
            </div>
            <span className="tabular-nums">{formatMoney(item.lineTotal)}</span>
            {itemAction?.(item)}
          </li>
        ))}
      </ul>
      {order.note && <p className="mt-3 rounded-lg bg-amber-50 px-3 py-2 text-sm">{order.note}</p>}
      {order.cancelReason && <p className="mt-3 text-sm text-chili-700">Lý do hủy: {order.cancelReason}</p>}
      <footer className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-line pt-3">
        <span className="font-bold tabular-nums">{formatMoney(order.totalAmount)}</span>
        {actions && <div className="flex gap-2">{actions}</div>}
      </footer>
    </article>
  )
}
