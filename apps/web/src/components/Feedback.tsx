import { LoaderCircle } from 'lucide-react'
import type { ReactNode } from 'react'
import { getErrorMessage } from '../lib/api.ts'
import { Button } from './Button.tsx'

export function Loading() {
  return (
    <div className="grid place-items-center py-16 text-muted" role="status">
      <LoaderCircle className="size-7 animate-spin" aria-hidden />
      <span className="sr-only">Đang tải</span>
    </div>
  )
}

export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="px-4 py-12 text-center">
      <p className="font-semibold">{title}</p>
      {children && <div className="mt-1 text-sm text-muted">{children}</div>}
    </div>
  )
}

export function LoadError({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  return (
    <div className="px-4 py-12 text-center" role="alert">
      <p className="font-semibold">Không tải được dữ liệu</p>
      <p className="mt-1 mb-4 text-sm text-muted">{getErrorMessage(error)}</p>
      <Button variant="secondary" onClick={onRetry}>
        Thử lại
      </Button>
    </div>
  )
}

interface QueryLike<T> {
  data: T | undefined
  error: unknown
  isPending: boolean
  refetch: () => unknown
}

/** Hiển thị đang tải / lỗi / dữ liệu của một query. Có dữ liệu cũ thì vẫn hiện dù lần tải lại bị lỗi. */
export function QueryView<T>({ query, children }: { query: QueryLike<T>; children: (data: T) => ReactNode }) {
  if (query.data !== undefined) return children(query.data)
  if (query.isPending) return <Loading />
  return <LoadError error={query.error} onRetry={() => void query.refetch()} />
}
