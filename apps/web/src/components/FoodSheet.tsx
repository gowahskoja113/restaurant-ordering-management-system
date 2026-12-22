import type { Food } from '@restaurant/shared'
import { useState } from 'react'
import { formatMoney } from '../lib/format.ts'
import { Button } from './Button.tsx'
import { FoodImage } from './FoodImage.tsx'
import { Modal } from './Modal.tsx'
import { Stepper } from './Stepper.tsx'

interface Props {
  food: Food
  onAdd: (quantity: number, note: string) => void
  onClose: () => void
}

export function FoodSheet({ food, onAdd, onClose }: Props) {
  const [quantity, setQuantity] = useState(1)
  const [note, setNote] = useState('')
  const available = food.status === 'AVAILABLE'

  return (
    <Modal title={food.name} onClose={onClose}>
      {food.imageUrl && <FoodImage src={food.imageUrl} className="mb-4 aspect-video w-full rounded-xl" />}
      <p className="text-xl font-bold text-leaf-700">{formatMoney(food.price)}</p>
      {food.description && <p className="mt-2 text-muted">{food.description}</p>}
      {available ? (
        <>
          <label className="mt-5 block text-sm font-medium">
            Ghi chú cho bếp
            <input
              className="field mt-1.5"
              value={note}
              maxLength={255}
              placeholder="Ví dụ: không cay, ít đá"
              onChange={(event) => setNote(event.target.value)}
            />
          </label>
          <div className="mt-5 flex items-center justify-between gap-4">
            <Stepper value={quantity} min={1} label={food.name} onChange={setQuantity} />
            <Button size="lg" className="min-w-0 flex-1 px-3!" onClick={() => onAdd(quantity, note.trim())}>
              Thêm {formatMoney(food.price * quantity)}
            </Button>
          </div>
        </>
      ) : (
        <p className="mt-5 rounded-lg bg-chili-50 px-4 py-3 text-sm font-medium text-chili-700">
          Món này hiện đã hết. Bạn chọn giúp món khác nhé.
        </p>
      )}
    </Modal>
  )
}
