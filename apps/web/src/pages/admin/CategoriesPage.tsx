import type { Category } from '@restaurant/shared'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Badge } from '../../components/Badge.tsx'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { FormModal } from '../../components/FormModal.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Table } from '../../components/Table.tsx'
import { api } from '../../lib/api.ts'
import { askConfirm } from '../../stores/confirm.ts'

export function CategoriesPage() {
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState<Category | 'new' | null>(null)
  const current = editing === 'new' ? null : editing
  const categories = useQuery({
    queryKey: ['menu', 'admin-categories'],
    queryFn: () => api.get<Category[]>('/admin/categories'),
  })
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['menu'] })
  const save = useMutation({
    mutationFn: (form: FormData) => {
      const body = Object.fromEntries(form)
      return current ? api.put(`/categories/${current.id}`, body) : api.post('/categories', body)
    },
    onSuccess: () => {
      toast.success('Đã lưu danh mục')
      setEditing(null)
      return invalidate()
    },
  })
  const remove = useMutation({
    mutationFn: (id: number) => api.delete(`/categories/${id}`),
    onSuccess: () => {
      toast.success('Đã xóa danh mục')
      return invalidate()
    },
  })

  const askRemove = async (category: Category) => {
    const accepted = await askConfirm({
      title: `Xóa danh mục "${category.name}"?`,
      description: 'Chỉ xóa được danh mục chưa có món.',
      confirmLabel: 'Xóa danh mục',
      danger: true,
    })
    if (accepted !== null) remove.mutate(category.id)
  }

  return (
    <>
      <PageHeader title="Danh mục">
        <Button onClick={() => setEditing('new')}>
          <Plus className="size-4" aria-hidden />
          Thêm danh mục
        </Button>
      </PageHeader>
      <QueryView query={categories}>
        {(data) =>
          data.length === 0 ? (
            <Empty title="Chưa có danh mục nào">Tạo danh mục trước rồi mới thêm được món.</Empty>
          ) : (
            <Table head={['Tên', 'Mô tả', 'Trạng thái', '']}>
              {data.map((category) => (
                <tr key={category.id}>
                  <td className="font-semibold">{category.name}</td>
                  <td className="text-muted">{category.description}</td>
                  <td>
                    <Badge tone={category.status === 'ACTIVE' ? 'done' : 'neutral'}>
                      {category.status === 'ACTIVE' ? 'Đang dùng' : 'Đang ẩn'}
                    </Badge>
                  </td>
                  <td className="text-right whitespace-nowrap">
                    <Button size="sm" variant="ghost" onClick={() => setEditing(category)}>
                      Sửa
                    </Button>
                    <Button size="sm" variant="ghost" className="text-chili-700" onClick={() => void askRemove(category)}>
                      Xóa
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
          )
        }
      </QueryView>
      {editing && (
        <FormModal
          title={current ? 'Sửa danh mục' : 'Thêm danh mục'}
          submitLabel="Lưu danh mục"
          submitting={save.isPending}
          onSubmit={(form) => save.mutate(form)}
          onClose={() => setEditing(null)}
        >
          <label>
            Tên
            <input name="name" className="field mt-1.5" required maxLength={100} defaultValue={current?.name} />
          </label>
          <label>
            Mô tả
            <textarea
              name="description"
              className="field mt-1.5"
              rows={2}
              maxLength={500}
              defaultValue={current?.description ?? ''}
            />
          </label>
          <label>
            Trạng thái
            <select name="status" className="field mt-1.5" defaultValue={current?.status ?? 'ACTIVE'}>
              <option value="ACTIVE">Đang dùng</option>
              <option value="INACTIVE">Ẩn khỏi menu, kèm mọi món bên trong</option>
            </select>
          </label>
        </FormModal>
      )}
    </>
  )
}
