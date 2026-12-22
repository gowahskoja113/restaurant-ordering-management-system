import type { Page } from '@restaurant/shared'
import { Button } from './Button.tsx'

export function Pagination({ data, onChange }: { data: Page<unknown>; onChange: (page: number) => void }) {
  if (data.totalPages <= 1) return null
  return (
    <nav className="mt-4 flex items-center justify-between gap-3 text-sm" aria-label="Phân trang">
      <Button variant="secondary" size="sm" disabled={data.page === 0} onClick={() => onChange(data.page - 1)}>
        Trang trước
      </Button>
      <span className="text-muted">
        Trang {data.page + 1} / {data.totalPages} ({data.totalElements} dòng)
      </span>
      <Button
        variant="secondary"
        size="sm"
        disabled={data.page + 1 >= data.totalPages}
        onClick={() => onChange(data.page + 1)}
      >
        Trang sau
      </Button>
    </nav>
  )
}
