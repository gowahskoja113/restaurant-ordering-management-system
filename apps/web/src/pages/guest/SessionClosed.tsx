import type { GuestSession } from '@restaurant/shared'
import { CircleCheckBig } from 'lucide-react'
import { Button } from '../../components/Button.tsx'
import { formatMoney } from '../../lib/format.ts'

export function SessionClosed({ session, onRestart }: { session: GuestSession; onRestart: () => void }) {
  const items = session.orders.filter((order) => order.status === 'COMPLETED').flatMap((order) => order.items)
  return (
    <main className="mx-auto max-w-md p-6 pt-12">
      <CircleCheckBig className="size-12 text-leaf-600" strokeWidth={1.5} aria-hidden />
      <h1 className="mt-4 text-3xl font-bold">{items.length ? 'Đã thanh toán, cảm ơn bạn!' : 'Lượt này đã kết thúc'}</h1>
      <p className="mt-2 text-muted">Hẹn gặp lại bạn lần sau.</p>
      {items.length > 0 && (
        <section className="mt-6 rounded-xl border border-line bg-white p-4">
          <h2 className="font-bold">Bàn {session.tableNumber}</h2>
          <ul className="mt-3 space-y-2 text-sm">
            {items.map((item) => (
              <li key={item.id} className="flex justify-between gap-4">
                <span>
                  {item.quantity}x {item.foodName}
                </span>
                <span className="tabular-nums">{formatMoney(item.lineTotal)}</span>
              </li>
            ))}
          </ul>
          <p className="mt-3 flex justify-between border-t border-line pt-3 font-bold">
            <span>Tổng cộng</span>
            <span className="tabular-nums">{formatMoney(session.totalAmount)}</span>
          </p>
        </section>
      )}
      <Button variant="secondary" className="mt-6 w-full" onClick={onRestart}>
        Bắt đầu lượt gọi món mới
      </Button>
    </main>
  )
}
