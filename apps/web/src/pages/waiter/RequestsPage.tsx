import type { Page, ServiceRequest } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { QueryView } from '../../components/Feedback.tsx'
import { PageHeader } from '../../components/PageHeader.tsx'
import { Pagination } from '../../components/Pagination.tsx'
import { PendingRequests } from '../../components/PendingRequests.tsx'
import { api } from '../../lib/api.ts'
import { formatDateTime } from '../../lib/format.ts'
import { REQUEST_TYPE } from '../../lib/labels.ts'

export function RequestsPage() {
  const [page, setPage] = useState(0)
  const done = useQuery({
    queryKey: ['requests', 'COMPLETED', page],
    queryFn: () => api.get<Page<ServiceRequest>>('/service-requests', { status: 'COMPLETED', page, size: 20 }),
  })
  return (
    <div className="max-w-2xl">
      <PageHeader title="Yêu cầu của khách" />
      <PendingRequests />
      <h2 className="mt-8 mb-2 text-lg font-bold">Đã xử lý</h2>
      <QueryView query={done}>
        {(data) => (
          <>
            <ul className="divide-y divide-line">
              {data.content.map((request) => (
                <li key={request.id} className="flex justify-between gap-3 py-3 text-sm">
                  <span>
                    <span className="font-semibold">Bàn {request.tableNumber}</span>, {REQUEST_TYPE[request.type]}
                  </span>
                  <span className="text-right text-muted">
                    {request.handledByName ?? 'Tự đóng'}
                    {request.handledAt && `, ${formatDateTime(request.handledAt)}`}
                  </span>
                </li>
              ))}
            </ul>
            <Pagination data={data} onChange={setPage} />
          </>
        )}
      </QueryView>
    </div>
  )
}
