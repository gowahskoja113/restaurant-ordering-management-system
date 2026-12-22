import type { RevenuePoint } from '@restaurant/shared'
import { useState } from 'react'
import { formatCompact, formatMoney } from '../lib/format.ts'
import { Table } from './Table.tsx'

type GroupBy = 'DAY' | 'MONTH'

function label(date: string, groupBy: GroupBy, full = false) {
  const [year, month, day] = date.split('-')
  if (groupBy === 'MONTH') return `${month}/${year}`
  return full ? `${day}/${month}/${year}` : `${day}/${month}`
}

/** Mốc trục tung tròn số (1, 2, 5 x 10^n), khoảng 4 vạch. */
function niceStep(max: number) {
  const raw = max / 4
  const power = 10 ** Math.floor(Math.log10(raw))
  return [1, 2, 5, 10].map((factor) => factor * power).find((step) => step >= raw)!
}

export function RevenueChart({ data, groupBy }: { data: RevenuePoint[]; groupBy: GroupBy }) {
  const [active, setActive] = useState<number | null>(null)
  const max = Math.max(...data.map((point) => point.revenue))

  if (!(max > 0)) {
    return <p className="py-10 text-center text-sm text-muted">Chưa có doanh thu trong khoảng thời gian này.</p>
  }

  const step = niceStep(max)
  const top = Math.ceil(max / step) * step
  const ticks = Array.from({ length: Math.round(top / step) + 1 }, (_, index) => index * step)
  const labelEvery = Math.ceil(data.length / 8)
  const point = active === null ? null : data[active]

  return (
    <div>
      <div className="relative ml-14 h-56" onMouseLeave={() => setActive(null)}>
        {ticks.map((tick) => (
          <div
            key={tick}
            className="absolute inset-x-0 border-t border-line"
            style={{ bottom: `${(tick / top) * 100}%` }}
          >
            <span className="absolute right-full -translate-y-1/2 pr-2 text-xs whitespace-nowrap text-muted tabular-nums">
              {formatCompact(tick)}
            </span>
          </div>
        ))}
        <div className="absolute inset-0 flex">
          {data.map((item, index) => (
            <button
              key={item.date}
              type="button"
              aria-label={`${label(item.date, groupBy, true)}: ${formatMoney(item.revenue)}`}
              onMouseEnter={() => setActive(index)}
              onFocus={() => setActive(index)}
              onBlur={() => setActive(null)}
              onClick={() => setActive(index)}
              className="flex h-full min-w-0 flex-1 items-end justify-center px-px"
            >
              <span
                className={`w-full max-w-6 rounded-t ${active === index ? 'bg-leaf-800' : 'bg-leaf-600'}`}
                style={{ height: `${(item.revenue / top) * 100}%` }}
              />
            </button>
          ))}
        </div>
        {point && active !== null && (
          <div
            role="status"
            className="pointer-events-none absolute -top-2 z-10 -translate-x-1/2 rounded-lg bg-ink px-3 py-2 text-center text-xs whitespace-nowrap text-white"
            style={{ left: `clamp(4rem, ${((active + 0.5) / data.length) * 100}%, calc(100% - 4rem))` }}
          >
            <span className="block text-sm font-bold tabular-nums">{formatMoney(point.revenue)}</span>
            {label(point.date, groupBy, true)}
          </div>
        )}
      </div>
      <div className="mt-2 ml-14 flex text-xs text-muted" aria-hidden>
        {data.map((item, index) => (
          <span key={item.date} className="flex min-w-0 flex-1 justify-center">
            {index % labelEvery === 0 && <span className="whitespace-nowrap">{label(item.date, groupBy)}</span>}
          </span>
        ))}
      </div>
      <details className="mt-4 text-sm">
        <summary className="w-fit cursor-pointer font-medium text-leaf-700">Xem dạng bảng</summary>
        <div className="mt-2 max-h-72 overflow-y-auto">
          <Table head={['Thời gian', 'Doanh thu']}>
            {data.map((item) => (
              <tr key={item.date}>
                <td>{label(item.date, groupBy, true)}</td>
                <td className="tabular-nums">{formatMoney(item.revenue)}</td>
              </tr>
            ))}
          </Table>
        </div>
      </details>
    </div>
  )
}
