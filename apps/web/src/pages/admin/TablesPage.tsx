import type { DiningTable } from '@restaurant/shared'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Printer } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Badge } from '../../components/Badge.tsx'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { FormModal } from '../../components/FormModal.tsx'
import { Modal } from '../../components/Modal.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Table } from '../../components/Table.tsx'
import { api } from '../../lib/api.ts'
import { TABLE_STATUS } from '../../lib/labels.ts'
import { askConfirm } from '../../stores/confirm.ts'

export function TablesPage() {
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState<DiningTable | 'new' | null>(null)
  const [qrTableId, setQrTableId] = useState<number | null>(null)
  const current = editing === 'new' ? null : editing
  const tables = useQuery({ queryKey: ['tables'], queryFn: () => api.get<DiningTable[]>('/tables') })
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['tables'] })
  const save = useMutation({
    mutationFn: (form: FormData) => {
      const body = { tableNumber: form.get('tableNumber'), capacity: Number(form.get('capacity')) }
      return current ? api.put(`/tables/${current.id}`, body) : api.post('/tables', body)
    },
    onSuccess: () => {
      toast.success('Đã lưu bàn')
      setEditing(null)
      return invalidate()
    },
  })
  const remove = useMutation({
    mutationFn: (id: number) => api.delete(`/tables/${id}`),
    onSuccess: () => {
      toast.success('Đã xóa bàn')
      return invalidate()
    },
  })
  const regenerate = useMutation({
    mutationFn: (id: number) => api.post(`/tables/${id}/regenerate-qr`),
    onSuccess: () => {
      toast.success('Đã đổi mã QR, hãy in lại')
      return invalidate()
    },
  })

  const askRemove = async (table: DiningTable) => {
    const accepted = await askConfirm({
      title: `Xóa bàn ${table.tableNumber}?`,
      description: 'Mã QR của bàn sẽ không dùng được nữa. Lịch sử order vẫn còn.',
      confirmLabel: 'Xóa bàn',
      danger: true,
    })
    if (accepted !== null) remove.mutate(table.id)
  }
  const askRegenerate = async (table: DiningTable) => {
    setQrTableId(null)
    const accepted = await askConfirm({
      title: `Đổi mã QR của bàn ${table.tableNumber}?`,
      description: 'Mã đang dán trên bàn sẽ hết hiệu lực ngay, bạn cần in và dán mã mới.',
      confirmLabel: 'Đổi mã QR',
      danger: true,
    })
    if (accepted !== null) await regenerate.mutateAsync(table.id).catch(() => undefined)
    setQrTableId(table.id)
  }

  const qrTable = tables.data?.find((table) => table.id === qrTableId)

  return (
    <>
      <PageHeader title="Bàn và mã QR">
        <Button onClick={() => setEditing('new')}>
          <Plus className="size-4" aria-hidden />
          Thêm bàn
        </Button>
      </PageHeader>
      <QueryView query={tables}>
        {(data) =>
          data.length === 0 ? (
            <Empty title="Chưa có bàn nào" />
          ) : (
            <Table head={['Số bàn', 'Số chỗ', 'Trạng thái', '']}>
              {data.map((table) => (
                <tr key={table.id}>
                  <td className="font-semibold">{table.tableNumber}</td>
                  <td>{table.capacity}</td>
                  <td>
                    <Badge tone={TABLE_STATUS[table.status].tone}>{TABLE_STATUS[table.status].text}</Badge>
                  </td>
                  <td className="text-right whitespace-nowrap">
                    <Button size="sm" variant="ghost" onClick={() => setQrTableId(table.id)}>
                      Mã QR
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => setEditing(table)}>
                      Sửa
                    </Button>
                    <Button size="sm" variant="ghost" className="text-chili-700" onClick={() => void askRemove(table)}>
                      Xóa
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
          )
        }
      </QueryView>

      {qrTable && (
        <Modal
          title={`Mã QR bàn ${qrTable.tableNumber}`}
          onClose={() => setQrTableId(null)}
          footer={
            <>
              <Button variant="secondary" onClick={() => void askRegenerate(qrTable)}>
                Đổi mã
              </Button>
              <Button onClick={() => window.print()}>
                <Printer className="size-4" aria-hidden />
                In mã QR
              </Button>
            </>
          }
        >
          <div className="print-area grid place-content-center justify-items-center gap-3 bg-white text-center">
            <p className="text-4xl font-bold">Bàn {qrTable.tableNumber}</p>
            <QRCodeSVG value={qrTable.qrUrl} size={240} level="M" title={`Mã QR bàn ${qrTable.tableNumber}`} />
            <p className="font-medium">Quét mã để xem menu và gọi món</p>
          </div>
          <a
            href={qrTable.qrUrl}
            target="_blank"
            rel="noreferrer"
            className="mt-4 block text-center text-sm break-all text-leaf-700 underline"
          >
            {qrTable.qrUrl}
          </a>
        </Modal>
      )}
      {editing && (
        <FormModal
          title={current ? 'Sửa bàn' : 'Thêm bàn'}
          submitLabel="Lưu bàn"
          submitting={save.isPending}
          onSubmit={(form) => save.mutate(form)}
          onClose={() => setEditing(null)}
        >
          <label>
            Số bàn
            <input
              name="tableNumber"
              className="field mt-1.5"
              required
              maxLength={20}
              placeholder="Ví dụ A01"
              defaultValue={current?.tableNumber}
            />
          </label>
          <label>
            Số chỗ
            <input
              name="capacity"
              type="number"
              className="field mt-1.5"
              required
              min={1}
              max={100}
              defaultValue={current?.capacity ?? 4}
            />
          </label>
        </FormModal>
      )}
    </>
  )
}
