import type { Payment } from '@restaurant/shared'
import { ExternalLink } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import { formatMoney } from '../lib/format.ts'

/** Mã VietQR của một payment PayOS đang chờ. */
export function OnlinePayment({ payment }: { payment: Payment }) {
  return (
    <div className="text-center">
      {payment.qrCode && (
        <div className="mx-auto w-fit rounded-xl border border-line bg-white p-4">
          <QRCodeSVG value={payment.qrCode} size={208} level="M" title="Mã QR chuyển khoản" />
        </div>
      )}
      <p className="mt-3 text-xl font-bold tabular-nums">{formatMoney(payment.amount)}</p>
      <p className="mt-1 text-sm text-muted">Quét bằng app ngân hàng. Màn hình tự cập nhật khi nhận được tiền.</p>
      {payment.checkoutUrl && (
        <a
          href={payment.checkoutUrl}
          className="mt-3 inline-flex items-center gap-1.5 font-semibold text-leaf-700 underline"
        >
          Mở trang thanh toán PayOS
          <ExternalLink className="size-4" aria-hidden />
        </a>
      )}
    </div>
  )
}
