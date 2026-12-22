import type { GuestSession, GuestTable } from '@restaurant/shared'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router'
import { Button } from '../../components/Button.tsx'
import { Loading } from '../../components/Feedback.tsx'
import { api, getErrorMessage, getErrorStatus } from '../../lib/api.ts'
import { useGuestStore } from '../../stores/guest.ts'

export function TableLandingPage() {
  const { qrToken = '' } = useParams()
  const navigate = useNavigate()
  const enter = useGuestStore((state) => state.enter)
  const table = useQuery({
    queryKey: ['guest', 'table', qrToken],
    queryFn: () => api.get<GuestTable>(`/guest/tables/${encodeURIComponent(qrToken)}`),
  })
  const open = useMutation({
    mutationFn: () => api.post<GuestSession>(`/guest/tables/${encodeURIComponent(qrToken)}/session`),
    onSuccess: (session) => {
      enter(qrToken, session.sessionToken)
      void navigate(`/table/${qrToken}/menu`)
    },
  })

  if (table.isPending) return <Loading />

  if (table.isError) {
    const invalid = getErrorStatus(table.error) === 404
    return (
      <main className="grid min-h-dvh place-content-center gap-3 p-6 text-center">
        <h1 className="text-2xl font-bold">{invalid ? 'Mã QR không còn dùng được' : 'Chưa mở được bàn'}</h1>
        <p className="text-muted">
          {invalid ? 'Nhờ nhân viên kiểm tra giúp mã QR trên bàn.' : getErrorMessage(table.error)}
        </p>
        {!invalid && (
          <Button className="mx-auto" onClick={() => void table.refetch()}>
            Thử lại
          </Button>
        )}
      </main>
    )
  }

  return (
    <main className="flex min-h-dvh flex-col justify-between bg-leaf-700 p-6 text-white">
      <div className="pt-12">
        <p className="text-lg text-leaf-100">Bạn đang ngồi tại</p>
        <h1 className="mt-1 text-6xl font-bold">Bàn {table.data.tableNumber}</h1>
        <p className="mt-4 max-w-xs text-leaf-100">
          {table.data.occupied
            ? 'Bàn đang có lượt gọi món. Vào để xem chung order và gọi thêm.'
            : 'Chọn món trên điện thoại, bếp nhận được ngay. Không cần đăng ký.'}
        </p>
      </div>
      <Button
        size="lg"
        className="mx-auto w-full max-w-md bg-white! text-leaf-800! hover:bg-leaf-50!"
        loading={open.isPending}
        onClick={() => open.mutate()}
      >
        Xem menu
      </Button>
    </main>
  )
}
