import { Link } from 'react-router'
import { MenuBrowser } from '../../components/MenuBrowser.tsx'
import { formatMoney } from '../../lib/format.ts'
import { cartCount, cartTotal, useCart } from '../../stores/cart.ts'
import { useGuestSession } from './useGuestSession.ts'

export function GuestMenuPage() {
  const { cartKey } = useGuestSession()
  const cart = useCart(cartKey)
  const count = cartCount(cart)
  return (
    <>
      <MenuBrowser cartKey={cartKey} />
      {count > 0 && (
        <div className="sticky bottom-20 z-10 mt-4">
          <Link
            to="../cart"
            className="flex min-h-13 items-center justify-between rounded-xl bg-leaf-700 px-5 font-semibold text-white shadow-lg hover:bg-leaf-800"
          >
            <span>Xem giỏ hàng ({count} món)</span>
            <span className="tabular-nums">{formatMoney(cartTotal(cart))}</span>
          </Link>
        </div>
      )}
    </>
  )
}
