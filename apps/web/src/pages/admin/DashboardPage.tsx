import type { DiningTable } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Badge } from '../../components/Badge.tsx'
import { QueryView } from '../../components/Feedback.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { api } from '../../lib/api.ts'
import { daysAgo } from '../../lib/format.ts'
import { TABLE_STATUS } from '../../lib/labels.ts'
import { RevenuePanel, SummaryPanel, TopFoodsPanel } from './ReportPanels.tsx'

export function DashboardPage() {
  const today = daysAgo(0)
  const weekAgo = daysAgo(6)
  const tables = useQuery({ queryKey: ['tables'], queryFn: () => api.get<DiningTable[]>('/tables') })
  return (
    <>
      <PageHeader title="Hôm nay" />
      <SummaryPanel from={today} to={today} />
      <section className="mt-6">
        <QueryView query={tables}>
          {(data) => {
            const busy = data.filter((table) => table.status !== 'AVAILABLE')
            return (
              <>
                <h2 className="mb-3 text-lg font-bold">
                  Đang phục vụ {busy.length} / {data.length} bàn
                </h2>
                <ul className="flex flex-wrap gap-2">
                  {busy.map((table) => (
                    <li key={table.id}>
                      <Link
                        to={`/waiter/tables/${table.id}`}
                        className="flex min-h-11 items-center gap-3 rounded-lg border border-line bg-white px-3 hover:bg-leaf-50"
                      >
                        <span className="font-bold">{table.tableNumber}</span>
                        <Badge tone={TABLE_STATUS[table.status].tone}>{TABLE_STATUS[table.status].text}</Badge>
                      </Link>
                    </li>
                  ))}
                </ul>
              </>
            )
          }}
        </QueryView>
      </section>
      <h2 className="mt-8 mb-3 text-xl font-bold">7 ngày qua</h2>
      <div className="grid items-start gap-4 xl:grid-cols-[3fr_2fr]">
        <RevenuePanel from={weekAgo} to={today} />
        <TopFoodsPanel from={weekAgo} to={today} />
      </div>
    </>
  )
}
