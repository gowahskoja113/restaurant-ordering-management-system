import type { Category, Food, Page } from '@restaurant/shared'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { FoodImage } from '../../components/FoodImage.tsx'
import { FormModal } from '../../components/FormModal.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { Table } from '../../components/Table.tsx'
import { api, getErrorMessage } from '../../lib/api.ts'
import { formatMoney } from '../../lib/format.ts'
import { useDebounced } from '../../lib/useDebounced.ts'
import { askConfirm } from '../../stores/confirm.ts'

export function FoodsPage() {
  const queryClient = useQueryClient()
  const [search, setSearch] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<Food | 'new' | null>(null)
  const current = editing === 'new' ? null : editing
  const keyword = useDebounced(search.trim())

  const categories = useQuery({
    queryKey: ['menu', 'admin-categories'],
    queryFn: () => api.get<Category[]>('/admin/categories'),
  })
  const foods = useQuery({
    queryKey: ['menu', 'admin-foods', keyword, categoryId, page],
    queryFn: () =>
      api.get<Page<Food>>('/admin/foods', {
        keyword: keyword || undefined,
        categoryId: categoryId || undefined,
        page,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  })
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['menu'] })

  const save = useMutation({
    mutationFn: async (form: FormData) => {
      const image = form.get('image')
      form.delete('image')
      const body = {
        ...Object.fromEntries(form),
        price: Number(form.get('price')),
        categoryId: Number(form.get('categoryId')),
      }
      const food = current
        ? await api.put<Food>(`/foods/${current.id}`, body)
        : await api.post<Food>('/foods', body)
      if (image instanceof File && image.size > 0) {
        const upload = new FormData()
        upload.append('file', image)
        // Món đã lưu xong; ảnh lỗi thì chỉ cảnh báo, tránh bấm lưu lại và tạo trùng món
        await api
          .post(`/foods/${food.id}/image`, upload)
          .catch((error: unknown) => toast.warning(`Đã lưu món nhưng chưa có ảnh. ${getErrorMessage(error)}`))
      }
    },
    onSuccess: () => {
      toast.success('Đã lưu món')
      setEditing(null)
      return invalidate()
    },
  })
  const toggle = useMutation({
    mutationFn: (food: Food) =>
      api.patch(`/foods/${food.id}/status`, {
        status: food.status === 'AVAILABLE' ? 'UNAVAILABLE' : 'AVAILABLE',
      }),
    onSettled: invalidate,
  })
  const remove = useMutation({
    mutationFn: (id: number) => api.delete(`/foods/${id}`),
    onSuccess: () => {
      toast.success('Đã xóa món')
      return invalidate()
    },
  })

  const askRemove = async (food: Food) => {
    const accepted = await askConfirm({
      title: `Xóa món "${food.name}"?`,
      description: 'Món biến mất khỏi menu. Order cũ vẫn giữ nguyên tên và giá.',
      confirmLabel: 'Xóa món',
      danger: true,
    })
    if (accepted !== null) remove.mutate(food.id)
  }

  return (
    <>
      <PageHeader title="Món ăn">
        <Button disabled={!categories.data?.length} onClick={() => setEditing('new')}>
          <Plus className="size-4" aria-hidden />
          Thêm món
        </Button>
      </PageHeader>
      <div className="mb-4 flex flex-wrap gap-3">
        <input
          type="search"
          className="field max-w-xs"
          placeholder="Tìm theo tên món"
          aria-label="Tìm theo tên món"
          value={search}
          onChange={(event) => {
            setSearch(event.target.value)
            setPage(0)
          }}
        />
        <select
          className="field w-auto"
          aria-label="Danh mục"
          value={categoryId}
          onChange={(event) => {
            setCategoryId(event.target.value)
            setPage(0)
          }}
        >
          <option value="">Mọi danh mục</option>
          {categories.data?.map((category) => (
            <option key={category.id} value={category.id}>
              {category.name}
            </option>
          ))}
        </select>
      </div>
      <QueryView query={foods}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty title="Không có món nào" />
          ) : (
            <>
              <Table head={['Món', 'Danh mục', 'Giá', 'Đang bán', '']}>
                {data.content.map((food) => (
                  <tr key={food.id}>
                    <td>
                      <div className="flex min-w-52 items-center gap-3">
                        <FoodImage src={food.imageUrl} className="size-12 shrink-0 rounded-lg" />
                        <span className="font-semibold">{food.name}</span>
                      </div>
                    </td>
                    <td className="whitespace-nowrap">{food.categoryName}</td>
                    <td className="tabular-nums">{formatMoney(food.price)}</td>
                    <td>
                      <button
                        type="button"
                        role="switch"
                        aria-checked={food.status === 'AVAILABLE'}
                        aria-label={`Đang bán ${food.name}`}
                        disabled={toggle.isPending}
                        onClick={() => toggle.mutate(food)}
                        className="group h-7 w-12 rounded-full bg-slate-300 p-1 transition-colors aria-checked:bg-leaf-600"
                      >
                        <span className="block size-5 rounded-full bg-white transition-transform group-aria-checked:translate-x-5" />
                      </button>
                    </td>
                    <td className="text-right whitespace-nowrap">
                      <Button size="sm" variant="ghost" onClick={() => setEditing(food)}>
                        Sửa
                      </Button>
                      <Button size="sm" variant="ghost" className="text-chili-700" onClick={() => void askRemove(food)}>
                        Xóa
                      </Button>
                    </td>
                  </tr>
                ))}
              </Table>
              <Pagination data={data} onChange={setPage} />
            </>
          )
        }
      </QueryView>
      {editing && (
        <FormModal
          title={current ? 'Sửa món' : 'Thêm món'}
          submitLabel="Lưu món"
          submitting={save.isPending}
          onSubmit={(form) => save.mutate(form)}
          onClose={() => setEditing(null)}
        >
          <label>
            Tên món
            <input name="name" className="field mt-1.5" required maxLength={150} defaultValue={current?.name} />
          </label>
          <div className="grid grid-cols-2 gap-3">
            <label>
              Giá (VND)
              <input
                name="price"
                type="number"
                className="field mt-1.5"
                required
                min={1}
                max={999_999_999}
                step={1}
                defaultValue={current?.price}
              />
            </label>
            <label>
              Danh mục
              <select name="categoryId" className="field mt-1.5" required defaultValue={current?.categoryId}>
                {categories.data?.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.name}
                  </option>
                ))}
              </select>
            </label>
          </div>
          <label>
            Mô tả
            <textarea
              name="description"
              className="field mt-1.5"
              rows={3}
              maxLength={1000}
              defaultValue={current?.description ?? ''}
            />
          </label>
          <label>
            Link ảnh
            <input
              name="imageUrl"
              type="url"
              className="field mt-1.5"
              maxLength={500}
              placeholder="https://"
              defaultValue={current?.imageUrl ?? ''}
            />
          </label>
          <label>
            Hoặc tải ảnh lên (JPG, PNG, WebP, tối đa 5MB)
            <input name="image" type="file" accept="image/jpeg,image/png,image/webp" className="field mt-1.5" />
          </label>
          <label>
            Trạng thái
            <select name="status" className="field mt-1.5" defaultValue={current?.status ?? 'AVAILABLE'}>
              <option value="AVAILABLE">Đang bán</option>
              <option value="UNAVAILABLE">Hết món</option>
            </select>
          </label>
        </FormModal>
      )}
    </>
  )
}
