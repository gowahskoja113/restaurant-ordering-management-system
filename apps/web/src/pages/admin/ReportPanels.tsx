import type { ReportSummary, RevenuePoint, TopFood } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { QueryView } from '../../components/Feedback.tsx'
import { RevenueChart } from '../../components/RevenueChart.tsx'
import { api } from '../../lib/api.ts'
import { formatMoney } from '../../lib/format.ts'

export interface Range {
  from: string
  to: string
}

const isValid = ({ from, to }: Range) => Boolean(from && to && from <= to)

export function SummaryPanel({ from, to }: Range) {
  const summary = useQuery({
    queryKey: ['reports', 'summary', from, to],
    queryFn: () => api.get<ReportSummary>('/admin/reports/summary', { from, to }),
    enabled: isValid({ from, to }),
  })
  return (
    <QueryView query={summary}>
      {(data) => (
        <dl className="grid grid-cols-2 gap-x-6 gap-y-5 rounded-xl border border-line bg-white p-5 lg:grid-cols-4">
          <Stat label="Doanh thu" value={formatMoney(data.revenue)} />
          <Stat
            label="Trung bình mỗi lượt khách"
            value={formatMoney(data.paymentCount ? data.revenue / data.paymentCount : 0)}
          />
          <Stat label="Số order" value={String(data.orderCount)} />
          <Stat label="Order bị hủy" value={String(data.cancelledOrderCount)} />
        </dl>
      )}
    </QueryView>
  )
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-sm text-muted">{label}</dt>
      <dd className="mt-1 text-2xl font-bold">{value}</dd>
    </div>
  )
}

export function RevenuePanel({ from, to, groupBy = 'DAY' }: Range & { groupBy?: 'DAY' | 'MONTH' }) {
  const revenue = useQuery({
    queryKey: ['reports', 'revenue', from, to, groupBy],
    queryFn: () => api.get<RevenuePoint[]>('/admin/reports/revenue', { from, to, groupBy }),
    enabled: isValid({ from, to }),
  })
  return (
    <section className="rounded-xl border border-line bg-white p-5">
      <h2 className="mb-6 text-lg font-bold">Doanh thu theo {groupBy === 'DAY' ? 'ngày' : 'tháng'}</h2>
      <QueryView query={revenue}>{(data) => <RevenueChart data={data} groupBy={groupBy} />}</QueryView>
    </section>
  )
}

export function TopFoodsPanel({ from, to }: Range) {
  const foods = useQuery({
    queryKey: ['reports', 'top-foods', from, to],
    queryFn: () => api.get<TopFood[]>('/admin/reports/top-foods', { from, to, limit: 10 }),
    enabled: isValid({ from, to }),
  })
  return (
    <section className="rounded-xl border border-line bg-white p-5">
      <h2 className="mb-3 text-lg font-bold">Món bán chạy</h2>
      <QueryView query={foods}>
        {(data) =>
          data.length === 0 ? (
            <p className="py-6 text-sm text-muted">Chưa có món nào được bán.</p>
          ) : (
            <ol className="space-y-3">
              {data.map((food) => (
                <li key={food.foodId}>
                  <div className="flex justify-between gap-3 text-sm">
                    <span className="font-medium">{food.foodName}</span>
                    <span className="shrink-0 tabular-nums">
                      {food.quantity} phần, {formatMoney(food.revenue)}
                    </span>
                  </div>
                  <div className="mt-1 h-2" aria-hidden>
                    <div
                      className="h-full rounded-r bg-leaf-600"
                      style={{ width: `${(food.quantity / data[0].quantity) * 100}%` }}
                    />
                  </div>
                </li>
              ))}
            </ol>
          )
        }
      </QueryView>
    </section>
  )
}
