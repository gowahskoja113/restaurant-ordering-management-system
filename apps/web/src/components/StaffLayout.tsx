import type { EventType, Page, ServiceRequest } from '@restaurant/shared'
import { useQuery } from '@tanstack/react-query'
import {
  Armchair,
  BellRing,
  ChartColumn,
  ChefHat,
  ClipboardList,
  CreditCard,
  History,
  LayoutDashboard,
  LogOut,
  Menu,
  Soup,
  Tags,
  Users,
  WifiOff,
  X,
  type LucideIcon,
} from 'lucide-react'
import { useState } from 'react'
import { Navigate, NavLink, Outlet, useLocation } from 'react-router'
import { toast } from 'sonner'
import { api } from '../lib/api.ts'
import { beep } from '../lib/beep.ts'
import { ROLE } from '../lib/labels.ts'
import { useInvalidateLive } from '../lib/orders.ts'
import { queryClient } from '../lib/queryClient.ts'
import { useRealtime } from '../lib/useRealtime.ts'
import { useAuthStore } from '../stores/auth.ts'
import { NotificationBell } from './NotificationBell.tsx'

interface NavItem {
  to: string
  label: string
  icon: LucideIcon
  badge?: number
}

/** Chỉ báo những việc mà khu vực đang mở cần làm. */
const WAITER_TOASTS: EventType[] = [
  'ITEM_READY',
  'ORDER_READY',
  'ORDER_CANCELLED',
  'CALL_WAITER',
  'SUPPORT_REQUESTED',
  'PAYMENT_REQUESTED',
  'PAYMENT_COMPLETED',
]
const KITCHEN_TOASTS: EventType[] = ['NEW_ORDER', 'ORDER_CANCELLED']

export function StaffLayout() {
  const { token, user, clear } = useAuthStore()
  const { pathname } = useLocation()
  const [menuOpen, setMenuOpen] = useState(false)
  const invalidate = useInvalidateLive()
  const servesTables = Boolean(user?.roles.some((role) => role === 'WAITER' || role === 'ADMIN'))
  const isKitchenOnly = !servesTables

  const requests = useQuery({
    queryKey: ['requests', 'PENDING'],
    queryFn: () => api.get<Page<ServiceRequest>>('/service-requests', { status: 'PENDING' }),
    enabled: Boolean(token) && servesTables,
  })

  const connected = useRealtime({
    topics: token ? [isKitchenOnly ? '/topic/kitchen' : '/topic/waiter'] : [],
    token,
    onConnect: () => void invalidate(),
    onMessage: (message) => {
      void invalidate()
      const relevant = pathname.startsWith('/kitchen')
        ? KITCHEN_TOASTS
        : pathname.startsWith('/waiter')
          ? WAITER_TOASTS
          : []
      if (relevant.includes(message.type)) {
        toast.info(message.message)
        beep()
      }
    },
  })

  if (!token || !user) return <Navigate to="/login" replace />

  const isAdmin = user.roles.includes('ADMIN')
  const groups: { title: string; items: NavItem[] }[] = []
  if (isAdmin) {
    groups.push({
      title: 'Quản trị',
      items: [
        { to: '/admin', label: 'Tổng quan', icon: LayoutDashboard },
        { to: '/admin/orders', label: 'Order', icon: ClipboardList },
        { to: '/admin/foods', label: 'Món ăn', icon: Soup },
        { to: '/admin/categories', label: 'Danh mục', icon: Tags },
        { to: '/admin/tables', label: 'Bàn và mã QR', icon: Armchair },
        { to: '/admin/users', label: 'Nhân viên', icon: Users },
        { to: '/admin/payments', label: 'Thanh toán', icon: CreditCard },
        { to: '/admin/reports', label: 'Báo cáo', icon: ChartColumn },
      ],
    })
  }
  if (servesTables) {
    groups.push({
      title: 'Phục vụ',
      items: [
        { to: '/waiter', label: 'Sơ đồ bàn', icon: Armchair },
        { to: '/waiter/orders', label: 'Order trong ngày', icon: ClipboardList },
        { to: '/waiter/requests', label: 'Yêu cầu', icon: BellRing, badge: requests.data?.totalElements },
      ],
    })
  }
  if (isAdmin || user.roles.includes('KITCHEN')) {
    groups.push({
      title: 'Bếp',
      items: [
        { to: '/kitchen', label: 'Bảng bếp', icon: ChefHat },
        { to: '/kitchen/history', label: 'Đã hoàn thành', icon: History },
      ],
    })
  }

  const logout = async () => {
    // Token vẫn bị xóa khỏi máy này kể cả khi không gọi được server
    await api.post('/auth/logout').catch(() => undefined)
    clear()
    queryClient.clear()
  }

  return (
    <div className="lg:pl-60">
      {menuOpen && (
        <div className="fixed inset-0 z-30 bg-ink/50 lg:hidden" onClick={() => setMenuOpen(false)} aria-hidden />
      )}
      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-60 flex-col bg-leaf-800 text-leaf-50 transition-transform max-lg:invisible max-lg:-translate-x-full ${menuOpen ? 'max-lg:visible max-lg:translate-x-0' : ''}`}
      >
        <div className="flex items-center justify-between py-3 pr-2 pl-4">
          <span className="text-lg font-bold">ROMS</span>
          <button
            type="button"
            className="grid size-11 place-items-center rounded-lg hover:bg-leaf-700 lg:hidden"
            aria-label="Đóng menu"
            onClick={() => setMenuOpen(false)}
          >
            <X className="size-5" aria-hidden />
          </button>
        </div>
        <nav className="flex-1 overflow-y-auto px-2 pb-4" aria-label="Chính">
          {groups.map((group) => (
            <div key={group.title} className="mb-4">
              {groups.length > 1 && <p className="px-3 py-1 text-xs text-leaf-100/70">{group.title}</p>}
              {group.items.map(({ to, label, icon: Icon, badge }) => (
                <NavLink
                  key={to}
                  to={to}
                  end={to.split('/').length === 2}
                  onClick={() => setMenuOpen(false)}
                  className="flex min-h-11 items-center gap-3 rounded-lg px-3 text-sm font-medium hover:bg-leaf-700 aria-[current=page]:bg-white aria-[current=page]:text-leaf-800"
                >
                  <Icon className="size-5 shrink-0" aria-hidden />
                  {label}
                  {Boolean(badge) && (
                    <span className="ml-auto grid h-6 min-w-6 place-items-center rounded-full bg-chili-600 px-1.5 text-xs font-bold text-white tabular-nums">
                      {badge}
                    </span>
                  )}
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
        <div className="flex items-center gap-2 border-t border-leaf-700 p-3">
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold">{user.fullName}</p>
            <p className="text-xs text-leaf-100/80">{user.roles.map((role) => ROLE[role]).join(', ')}</p>
          </div>
          <button
            type="button"
            onClick={() => void logout()}
            aria-label="Đăng xuất"
            title="Đăng xuất"
            className="grid size-11 place-items-center rounded-lg hover:bg-leaf-700"
          >
            <LogOut className="size-5" aria-hidden />
          </button>
        </div>
      </aside>

      <header className="sticky top-0 z-20 flex h-14 items-center gap-2 border-b border-line bg-white px-3 lg:px-6">
        <button
          type="button"
          className="grid size-11 place-items-center rounded-lg hover:bg-leaf-50 lg:hidden"
          aria-label="Mở menu"
          onClick={() => setMenuOpen(true)}
        >
          <Menu className="size-5" aria-hidden />
        </button>
        <div className="ml-auto flex items-center gap-3">
          {!connected && (
            <span className="flex items-center gap-1.5 text-sm font-medium text-chili-700">
              <WifiOff className="size-4" aria-hidden />
              Mất kết nối real-time
            </span>
          )}
          <NotificationBell />
        </div>
      </header>
      <main className="p-4 lg:p-6">
        <Outlet />
      </main>
    </div>
  )
}
