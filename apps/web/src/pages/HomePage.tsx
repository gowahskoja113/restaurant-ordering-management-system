import { QrCode } from 'lucide-react'
import { Link } from 'react-router'
import { useGuestStore } from '../stores/guest.ts'

export function HomePage() {
  const { sessions, lastQrToken } = useGuestStore()
  const current = lastQrToken && sessions[lastQrToken] ? lastQrToken : null
  return (
    <main className="grid min-h-dvh place-items-center bg-leaf-700 p-6 text-white">
      <div className="max-w-sm">
        <QrCode className="size-14" strokeWidth={1.5} aria-hidden />
        <h1 className="mt-6 text-3xl font-bold text-balance">Quét mã QR trên bàn để gọi món</h1>
        <p className="mt-3 text-leaf-100">Mở camera điện thoại và hướng vào mã QR đặt trên bàn của bạn.</p>
        <div className="mt-8 flex flex-col gap-3">
          {current && (
            <Link
              to={`/table/${current}/menu`}
              className="grid min-h-13 place-items-center rounded-lg bg-white font-semibold text-leaf-800"
            >
              Quay lại bàn của tôi
            </Link>
          )}
          <Link to="/login" className="font-semibold underline underline-offset-4">
            Nhân viên đăng nhập
          </Link>
        </div>
      </div>
    </main>
  )
}
