import type { Food } from '@restaurant/shared'
import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import { uuid } from '../lib/uuid.ts'

export const MAX_QUANTITY = 99

export interface CartLine {
  id: string
  food: Pick<Food, 'id' | 'name' | 'price' | 'imageUrl'>
  quantity: number
  note: string
}

export interface Cart {
  lines: CartLine[]
  note: string
  /**
   * Gửi kèm khi đặt món. Giữ nguyên khi thử lại sau lỗi mạng để backend nhận ra request trùng,
   * chỉ đổi khi nội dung giỏ thay đổi.
   */
  requestId: string
}

interface CartState {
  carts: Record<string, Cart>
  add: (key: string, food: Food, quantity: number, note: string) => void
  setQuantity: (key: string, lineId: string, quantity: number) => void
  setNote: (key: string, note: string) => void
  clear: (key: string) => void
}

const EMPTY: Cart = { lines: [], note: '', requestId: '' }

export const useCartStore = create<CartState>()(
  persist(
    (set) => {
      const update = (key: string, change: (cart: Cart) => Partial<Cart>) =>
        set((state) => {
          const cart = state.carts[key] ?? EMPTY
          return { carts: { ...state.carts, [key]: { ...cart, ...change(cart), requestId: uuid() } } }
        })

      return {
        carts: {},
        add: (key, food, quantity, note) =>
          update(key, ({ lines }) => {
            const existing = lines.find((line) => line.food.id === food.id && line.note === note)
            if (existing) {
              return {
                lines: lines.map((line) =>
                  line === existing
                    ? { ...line, quantity: Math.min(MAX_QUANTITY, line.quantity + quantity) }
                    : line,
                ),
              }
            }
            const { id, name, price, imageUrl } = food
            return { lines: [...lines, { id: uuid(), food: { id, name, price, imageUrl }, quantity, note }] }
          }),
        setQuantity: (key, lineId, quantity) =>
          update(key, ({ lines }) => ({
            lines:
              quantity <= 0
                ? lines.filter((line) => line.id !== lineId)
                : lines.map((line) => (line.id === lineId ? { ...line, quantity } : line)),
          })),
        setNote: (key, note) => update(key, () => ({ note })),
        clear: (key) =>
          set((state) => {
            const { [key]: _, ...carts } = state.carts
            return { carts }
          }),
      }
    },
    { name: 'roms-carts' },
  ),
)

export const useCart = (key: string) => useCartStore((state) => state.carts[key] ?? EMPTY)

export const cartCount = (cart: Cart) => cart.lines.reduce((sum, line) => sum + line.quantity, 0)
export const cartTotal = (cart: Cart) => cart.lines.reduce((sum, line) => sum + line.food.price * line.quantity, 0)

export const toOrderItems = (cart: Cart) =>
  cart.lines.map((line) => ({ foodId: line.food.id, quantity: line.quantity, note: line.note || null }))
