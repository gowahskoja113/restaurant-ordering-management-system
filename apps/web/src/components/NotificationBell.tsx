import type { NotificationMessage } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import { Bell } from 'lucide-react'
import { useState } from 'react'
import { api } from '../lib/api.ts'
import { formatDateTime } from '../lib/format.ts'
import { Empty, QueryView } from './Feedback.tsx'
import { Modal } from './Modal.tsx'

const SEEN_KEY = 'roms-notifications-seen'

export function NotificationBell() {
  const [open, setOpen] = useState(false)
  const [seenAt, setSeenAt] = useState(() => localStorage.getItem(SEEN_KEY) ?? '')
  const notifications = useQuery({
    queryKey: ['notifications'],
    queryFn: () => api.get<NotificationMessage[]>('/notifications'),
  })
  const latest = notifications.data?.[0]?.createdAt ?? ''
  const unread = notifications.data?.filter((item) => item.createdAt > seenAt).length ?? 0

  const markSeen = () => {
    localStorage.setItem(SEEN_KEY, latest)
    setSeenAt(latest)
  }

  return (
    <>
      <button
        type="button"
        aria-label={unread ? `Thông báo, ${unread} chưa xem` : 'Thông báo'}
        className="relative grid size-11 place-items-center rounded-lg hover:bg-leaf-50"
        onClick={() => {
          setOpen(true)
          markSeen()
        }}
      >
        <Bell className="size-5" aria-hidden />
        {unread > 0 && (
          <span className="absolute top-1 right-1 grid h-5 min-w-5 place-items-center rounded-full bg-chili-600 px-1 text-xs font-bold text-white tabular-nums">
            {unread}
          </span>
        )}
      </button>
      {open && (
        <Modal
          title="Thông báo gần đây"
          onClose={() => {
            setOpen(false)
            markSeen()
          }}
        >
          <QueryView query={notifications}>
            {(items) =>
              items.length === 0 ? (
                <Empty title="Chưa có thông báo nào" />
              ) : (
                <ul className="divide-y divide-line">
                  {items.map((item) => (
                    <li key={item.createdAt + item.message} className="py-3">
                      <p className="font-medium">{item.message}</p>
                      <p className="text-sm text-muted">{formatDateTime(item.createdAt)}</p>
                    </li>
                  ))}
                </ul>
              )
            }
          </QueryView>
        </Modal>
      )}
    </>
  )
}
