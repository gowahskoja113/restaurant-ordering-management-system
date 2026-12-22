import { createBrowserRouter, redirect, type RouteObject } from 'react-router'
import type { RoleName } from '@restaurant/shared'
import { homePath, useAuthStore } from './stores/auth.ts'
import { ErrorPage } from './pages/ErrorPage.tsx'
import { PageFallback } from './pages/PageFallback.tsx'

/** Chặn sớm ở giao diện; quyền thật sự do backend kiểm tra. */
const requireRole =
  (...allowed: RoleName[]) =>
  () => {
    const { token, user } = useAuthStore.getState()
    if (!token || !user) return redirect('/login')
    if (!user.roles.some((role) => allowed.includes(role))) return redirect(homePath(user.roles))
    return null
  }

const staffLayout = async () => ({ Component: (await import('./components/StaffLayout.tsx')).StaffLayout })

// Mỗi trang tải riêng, để điện thoại của khách không phải tải code trang quản trị
const routes: RouteObject[] = [
  { path: '/', lazy: async () => ({ Component: (await import('./pages/HomePage.tsx')).HomePage }) },
  { path: '/login', lazy: async () => ({ Component: (await import('./pages/LoginPage.tsx')).LoginPage }) },
  {
    path: '/payment/:result',
    lazy: async () => ({ Component: (await import('./pages/guest/PaymentResultPage.tsx')).PaymentResultPage }),
  },
  {
    path: '/table/:qrToken',
    lazy: async () => ({ Component: (await import('./pages/guest/TableLandingPage.tsx')).TableLandingPage }),
  },
  {
    path: '/table/:qrToken',
    lazy: async () => ({ Component: (await import('./pages/guest/GuestLayout.tsx')).GuestLayout }),
    children: [
      {
        path: 'menu',
        lazy: async () => ({ Component: (await import('./pages/guest/GuestMenuPage.tsx')).GuestMenuPage }),
      },
      {
        path: 'cart',
        lazy: async () => ({ Component: (await import('./pages/guest/GuestCartPage.tsx')).GuestCartPage }),
      },
      {
        path: 'orders',
        lazy: async () => ({ Component: (await import('./pages/guest/GuestOrdersPage.tsx')).GuestOrdersPage }),
      },
    ],
  },
  {
    path: '/waiter',
    loader: requireRole('WAITER', 'ADMIN'),
    lazy: staffLayout,
    children: [
      {
        index: true,
        lazy: async () => ({ Component: (await import('./pages/waiter/FloorPage.tsx')).FloorPage }),
      },
      {
        path: 'tables/:tableId',
        lazy: async () => ({ Component: (await import('./pages/waiter/TablePage.tsx')).TablePage }),
      },
      {
        path: 'tables/:tableId/order',
        lazy: async () => ({ Component: (await import('./pages/waiter/StaffOrderPage.tsx')).StaffOrderPage }),
      },
      {
        path: 'orders',
        lazy: async () => ({ Component: (await import('./pages/waiter/WaiterOrdersPage.tsx')).WaiterOrdersPage }),
      },
      {
        path: 'requests',
        lazy: async () => ({ Component: (await import('./pages/waiter/RequestsPage.tsx')).RequestsPage }),
      },
    ],
  },
  {
    path: '/kitchen',
    loader: requireRole('KITCHEN', 'ADMIN'),
    lazy: staffLayout,
    children: [
      {
        index: true,
        lazy: async () => ({ Component: (await import('./pages/kitchen/KitchenBoardPage.tsx')).KitchenBoardPage }),
      },
      {
        path: 'history',
        lazy: async () => ({
          Component: (await import('./pages/kitchen/KitchenHistoryPage.tsx')).KitchenHistoryPage,
        }),
      },
    ],
  },
  {
    path: '/admin',
    loader: requireRole('ADMIN'),
    lazy: staffLayout,
    children: [
      {
        index: true,
        lazy: async () => ({ Component: (await import('./pages/admin/DashboardPage.tsx')).DashboardPage }),
      },
      {
        path: 'orders',
        lazy: async () => ({ Component: (await import('./pages/admin/OrdersPage.tsx')).OrdersPage }),
      },
      {
        path: 'foods',
        lazy: async () => ({ Component: (await import('./pages/admin/FoodsPage.tsx')).FoodsPage }),
      },
      {
        path: 'categories',
        lazy: async () => ({ Component: (await import('./pages/admin/CategoriesPage.tsx')).CategoriesPage }),
      },
      {
        path: 'tables',
        lazy: async () => ({ Component: (await import('./pages/admin/TablesPage.tsx')).TablesPage }),
      },
      {
        path: 'users',
        lazy: async () => ({ Component: (await import('./pages/admin/UsersPage.tsx')).UsersPage }),
      },
      {
        path: 'payments',
        lazy: async () => ({ Component: (await import('./pages/admin/PaymentsPage.tsx')).PaymentsPage }),
      },
      {
        path: 'reports',
        lazy: async () => ({ Component: (await import('./pages/admin/ReportsPage.tsx')).ReportsPage }),
      },
    ],
  },
]

export const router = createBrowserRouter([
  { HydrateFallback: PageFallback, ErrorBoundary: ErrorPage, children: routes },
])
