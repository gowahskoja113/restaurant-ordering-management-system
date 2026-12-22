import type { ReactNode } from 'react'
import { formatMoney } from '../lib/format.ts'
import { cartTotal, useCart, useCartStore } from '../stores/cart.ts'
import { Button } from './Button.tsx'
import { Empty } from './Feedback.tsx'
import { Stepper } from './Stepper.tsx'

interface Props {
  cartKey: string
  submitLabel: string
  submitting: boolean
  onSubmit: () => void
  emptyAction?: ReactNode
}

export function CartPanel({ cartKey, submitLabel, submitting, onSubmit, emptyAction }: Props) {
  const cart = useCart(cartKey)
  const { setQuantity, setNote } = useCartStore.getState()

  if (cart.lines.length === 0) {
    return <Empty title="Giỏ hàng đang trống">{emptyAction ?? 'Chọn món từ menu để bắt đầu.'}</Empty>
  }

  return (
    <div>
      <ul className="divide-y divide-line">
        {cart.lines.map((line) => (
          <li key={line.id} className="flex items-center justify-between gap-3 py-3">
            <div className="min-w-0">
              <p className="font-semibold">{line.food.name}</p>
              {line.note && <p className="text-sm text-muted">{line.note}</p>}
              <p className="mt-0.5 text-sm font-medium tabular-nums">
                {formatMoney(line.food.price * line.quantity)}
              </p>
            </div>
            <Stepper
              value={line.quantity}
              label={line.food.name}
              onChange={(quantity) => setQuantity(cartKey, line.id, quantity)}
            />
          </li>
        ))}
      </ul>
      <label className="mt-3 block text-sm font-medium">
        Ghi chú chung
        <textarea
          className="field mt-1.5"
          rows={2}
          maxLength={500}
          placeholder="Ví dụ: mang món khai vị ra trước"
          value={cart.note}
          onChange={(event) => setNote(cartKey, event.target.value)}
        />
      </label>
      <div className="mt-4 flex items-baseline justify-between">
        <span className="text-muted">Tạm tính</span>
        <span className="text-xl font-bold tabular-nums">{formatMoney(cartTotal(cart))}</span>
      </div>
      <Button size="lg" className="mt-3 w-full" loading={submitting} onClick={onSubmit}>
        {submitLabel}
      </Button>
    </div>
  )
}
