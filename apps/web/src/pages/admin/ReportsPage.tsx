import { useState } from 'react'
import { PageHeader } from '../../components/PageHeader.tsx'
import { daysAgo } from '../../lib/format.ts'
import { RevenuePanel, SummaryPanel, TopFoodsPanel } from './ReportPanels.tsx'

export function ReportsPage() {
  const [from, setFrom] = useState(() => daysAgo(29))
  const [to, setTo] = useState(() => daysAgo(0))
  const [groupBy, setGroupBy] = useState<'DAY' | 'MONTH'>('DAY')
  const invalid = !from || !to || from > to
  return (
    <>
      <PageHeader title="Báo cáo" />
      <div className="mb-5 flex flex-wrap items-end gap-3">
        <label className="text-sm font-medium">
          Từ ngày
          <input type="date" className="field mt-1" value={from} max={to} onChange={(e) => setFrom(e.target.value)} />
        </label>
        <label className="text-sm font-medium">
          Đến ngày
          <input type="date" className="field mt-1" value={to} min={from} onChange={(e) => setTo(e.target.value)} />
        </label>
        <label className="text-sm font-medium">
          Nhóm theo
          <select
            className="field mt-1"
            value={groupBy}
            onChange={(e) => setGroupBy(e.target.value as 'DAY' | 'MONTH')}
          >
            <option value="DAY">Ngày</option>
            <option value="MONTH">Tháng</option>
          </select>
        </label>
      </div>
      {invalid ? (
        <p className="text-chili-700">Chọn ngày bắt đầu trước hoặc bằng ngày kết thúc.</p>
      ) : (
        <div className="space-y-4">
          <SummaryPanel from={from} to={to} />
          <div className="grid items-start gap-4 xl:grid-cols-[3fr_2fr]">
            <RevenuePanel from={from} to={to} groupBy={groupBy} />
            <TopFoodsPanel from={from} to={to} />
          </div>
        </div>
      )}
    </>
  )
}
