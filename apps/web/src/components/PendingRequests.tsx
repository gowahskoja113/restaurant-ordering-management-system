import type { Page, ServiceRequest } from '@restaurant/shared'
import { useMutation, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api } from '../lib/api.ts'
import { formatElapsed, minutesSince } from '../lib/format.ts'
import { REQUEST_TYPE } from '../lib/labels.ts'
import { useInvalidateLive } from '../lib/orders.ts'
import { useNow } from '../lib/useNow.ts'
import { Button } from './Button.tsx'
import { QueryView } from './Feedback.tsx'

export function PendingRequests() {
  const now = useNow()
  const invalidate = useInvalidateLive()
  const requests = useQuery({
    queryKey: ['requests', 'PENDING'],
    queryFn: () => api.get<Page<ServiceRequest>>('/service-requests', { status: 'PENDING' }),
  })
  const complete = useMutation({
    mutationFn: (id: number) => api.patch(`/service-requests/${id}/complete`),
    onSettled: invalidate,
  })

  return (
    <QueryView query={requests}>
      {({ content }) =>
        content.length === 0 ? (
          <p className="text-sm text-muted">Không có yêu cầu nào đang chờ.</p>
        ) : (
          <ul className="divide-y divide-line rounded-xl border border-line bg-white px-4">
            {content.map((request) => (
              <li key={request.id} className="flex items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <Link to={`/waiter/tables/${request.tableId}`} className="font-semibold underline-offset-2 hover:underline">
                    Bàn {request.tableNumber}
                  </Link>
                  <p className="text-sm text-muted">
                    {REQUEST_TYPE[request.type]}, {formatElapsed(minutesSince(request.createdAt, now))}
                  </p>
                </div>
                <Button
                  size="sm"
                  variant="secondary"
                  loading={complete.isPending && complete.variables === request.id}
                  onClick={() => complete.mutate(request.id)}
                >
                  Đã xử lý
                </Button>
              </li>
            ))}
          </ul>
        )
      }
    </QueryView>
  )
}
