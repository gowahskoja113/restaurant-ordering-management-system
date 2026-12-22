import type { Page, RoleName, User } from '@restaurant/shared'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Badge } from '../../components/Badge.tsx'
import { Button } from '../../components/Button.tsx'
import { Empty, QueryView } from '../../components/Feedback.tsx'
import { FormModal } from '../../components/FormModal.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { Table } from '../../components/Table.tsx'
import { api } from '../../lib/api.ts'
import { ROLE } from '../../lib/labels.ts'
import { useDebounced } from '../../lib/useDebounced.ts'
import { useAuthStore } from '../../stores/auth.ts'

export function UsersPage() {
  const queryClient = useQueryClient()
  const me = useAuthStore((state) => state.user)
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<User | 'new' | null>(null)
  const current = editing === 'new' ? null : editing
  const keyword = useDebounced(search.trim())
  const users = useQuery({
    queryKey: ['users', keyword, page],
    queryFn: () => api.get<Page<User>>('/users', { keyword: keyword || undefined, page }),
    placeholderData: keepPreviousData,
  })
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['users'] })
  const save = useMutation({
    mutationFn: (form: FormData) => {
      const body = {
        ...Object.fromEntries(form),
        password: form.get('password') || null,
        roles: form.getAll('roles'),
      }
      return current ? api.put(`/users/${current.id}`, body) : api.post('/users', body)
    },
    onSuccess: () => {
      toast.success('Đã lưu tài khoản')
      setEditing(null)
      return invalidate()
    },
  })
  const toggleLock = useMutation({
    mutationFn: (user: User) => api.patch(`/users/${user.id}/${user.status === 'ACTIVE' ? 'lock' : 'unlock'}`),
    onSettled: invalidate,
  })

  return (
    <>
      <PageHeader title="Nhân viên">
        <Button onClick={() => setEditing('new')}>
          <Plus className="size-4" aria-hidden />
          Thêm nhân viên
        </Button>
      </PageHeader>
      <input
        type="search"
        className="field mb-4 max-w-xs"
        placeholder="Tìm theo tên"
        aria-label="Tìm theo tên"
        value={search}
        onChange={(event) => {
          setSearch(event.target.value)
          setPage(0)
        }}
      />
      <QueryView query={users}>
        {(data) =>
          data.content.length === 0 ? (
            <Empty title="Không tìm thấy nhân viên nào" />
          ) : (
            <>
              <Table head={['Họ tên', 'Tên đăng nhập', 'Vai trò', 'Liên hệ', 'Trạng thái', '']}>
                {data.content.map((user) => (
                  <tr key={user.id}>
                    <td className="font-semibold">{user.fullName}</td>
                    <td>{user.username}</td>
                    <td>{user.roles.map((role) => ROLE[role]).join(', ')}</td>
                    <td className="text-muted">{[user.phone, user.email].filter(Boolean).join(', ')}</td>
                    <td>
                      <Badge tone={user.status === 'ACTIVE' ? 'done' : 'danger'}>
                        {user.status === 'ACTIVE' ? 'Hoạt động' : 'Đã khóa'}
                      </Badge>
                    </td>
                    <td className="text-right whitespace-nowrap">
                      <Button size="sm" variant="ghost" onClick={() => setEditing(user)}>
                        Sửa
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        disabled={user.id === me?.id || toggleLock.isPending}
                        onClick={() => toggleLock.mutate(user)}
                      >
                        {user.status === 'ACTIVE' ? 'Khóa' : 'Mở khóa'}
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
          title={current ? `Sửa tài khoản ${current.username}` : 'Thêm nhân viên'}
          submitLabel="Lưu tài khoản"
          submitting={save.isPending}
          onSubmit={(form) => save.mutate(form)}
          onClose={() => setEditing(null)}
        >
          {!current && (
            <label>
              Tên đăng nhập
              <input
                name="username"
                className="field mt-1.5"
                required
                minLength={3}
                maxLength={50}
                autoComplete="off"
              />
            </label>
          )}
          <label>
            {current ? 'Mật khẩu mới (bỏ trống nếu không đổi)' : 'Mật khẩu (từ 8 ký tự)'}
            <input
              name="password"
              type="password"
              className="field mt-1.5"
              required={!current}
              minLength={8}
              maxLength={72}
              autoComplete="new-password"
            />
          </label>
          <label>
            Họ tên
            <input name="fullName" className="field mt-1.5" required maxLength={100} defaultValue={current?.fullName} />
          </label>
          <div className="grid grid-cols-2 gap-3">
            <label>
              Email
              <input
                name="email"
                type="email"
                className="field mt-1.5"
                maxLength={100}
                defaultValue={current?.email ?? ''}
              />
            </label>
            <label>
              Số điện thoại
              <input
                name="phone"
                type="tel"
                className="field mt-1.5"
                maxLength={20}
                defaultValue={current?.phone ?? ''}
              />
            </label>
          </div>
          <fieldset>
            <legend className="text-sm font-medium">Vai trò</legend>
            <div className="mt-1.5 flex flex-wrap gap-x-6">
              {(Object.keys(ROLE) as RoleName[]).map((role) => (
                <label key={role} className="flex! min-h-11 items-center gap-2">
                  <input
                    type="checkbox"
                    name="roles"
                    value={role}
                    className="size-5 accent-leaf-700"
                    defaultChecked={current ? current.roles.includes(role) : role === 'WAITER'}
                  />
                  {ROLE[role]}
                </label>
              ))}
            </div>
          </fieldset>
        </FormModal>
      )}
    </>
  )
}
