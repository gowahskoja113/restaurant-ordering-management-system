import type { PaymentStatus } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router'
import { Button } from '../../components/Button.tsx'
import { Loading } from '../../components/Feedback.tsx'
import { api, getErrorMessage } from '../../lib/api.ts'
import { useGuestStore } from '../../stores/guest.ts'

const TEXT: Record<PaymentStatus, { title: string; description: string }> = {
  PAID: { title: 'Thanh toán thành công', description: 'Cảm ơn bạn, hẹn gặp lại lần sau.' },
  PENDING: {
    title: 'Chưa nhận được tiền',
    description: 'Ngân hàng có thể cần thêm vài giây. Bấm kiểm tra lại sau ít phút.',
  },
  CANCELLED: { title: 'Đã hủy thanh toán', description: 'Bạn có thể thử lại hoặc thanh toán tại quầy.' },
}

/** PayOS chuyển khách về đây. Tham số trên URL có thể bị sửa, nên kết quả luôn hỏi lại backend. */
export function PaymentResultPage() {
  const [params] = useSearchParams()
  const orderCode = params.get('orderCode')
  const qrToken = useGuestStore((state) => state.lastQrToken)
  const result = useQuery({
    queryKey: ['guest', 'payment-result', orderCode],
    queryFn: () => api.post<{ status: PaymentStatus }>(`/guest/payments/${Number(orderCode)}/sync`),
    enabled: Boolean(orderCode),
    staleTime: Infinity,
  })

  if (orderCode && result.isPending) return <Loading />
  const status = result.data?.status
  return (
    <main className="mx-auto grid min-h-dvh max-w-md content-center gap-3 p-6">
      <h1 className="text-3xl font-bold">{status ? TEXT[status].title : 'Chưa kiểm tra được kết quả'}</h1>
      <p className="text-muted">
        {status ? TEXT[status].description : orderCode ? getErrorMessage(result.error) : 'Thiếu mã giao dịch.'}
      </p>
      {status !== 'PAID' && status !== 'CANCELLED' && orderCode && (
        <Button className="mt-3" loading={result.isFetching} onClick={() => void result.refetch()}>
          Kiểm tra lại
        </Button>
      )}
      {qrToken && (
        <Link to={`/table/${qrToken}/orders`} className="mt-3 font-semibold text-leaf-700 underline">
          Quay lại bàn của tôi
        </Link>
      )}
    </main>
  )
}
