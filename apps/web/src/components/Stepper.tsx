import { Minus, Plus } from 'lucide-react'
import { MAX_QUANTITY } from '../stores/cart.ts'

interface Props {
  value: number
  min?: number
  label: string
  onChange: (value: number) => void
}

export function Stepper({ value, min = 0, label, onChange }: Props) {
  const button =
    'grid size-10 place-items-center rounded-lg border border-line bg-white hover:bg-leaf-50 disabled:opacity-40'
  return (
    <div className="flex items-center gap-1" role="group" aria-label={`Số lượng ${label}`}>
      <button
        type="button"
        className={button}
        aria-label="Giảm"
        disabled={value <= min}
        onClick={() => onChange(value - 1)}
      >
        <Minus className="size-4" aria-hidden />
      </button>
      <span className="w-8 text-center font-semibold tabular-nums" aria-live="polite">
        {value}
      </span>
      <button
        type="button"
        className={button}
        aria-label="Tăng"
        disabled={value >= MAX_QUANTITY}
        onClick={() => onChange(value + 1)}
      >
        <Plus className="size-4" aria-hidden />
      </button>
    </div>
  )
}
