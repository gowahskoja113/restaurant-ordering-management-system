import type { Order, OrderStatus, OrderItemStatus } from '@restaurant/shared'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from './api.ts'

/** Mọi dữ liệu thay đổi theo hoạt động của bàn. Dùng khi có sự kiện real-time hoặc sau khi thao tác. */
export const LIVE_KEYS = ['orders', 'tables', 'bill', 'requests', 'notifications', 'payments', 'reports']

export function useInvalidateLive() {
  const queryClient = useQueryClient()
  return () =>
    queryClient.invalidateQueries({ predicate: (query) => LIVE_KEYS.includes(String(query.queryKey[0])) })
}

export function useOrderStatusMutation() {
  const invalidate = useInvalidateLive()
  return useMutation({
    mutationFn: ({ id, status, reason }: { id: number; status: OrderStatus; reason?: string }) =>
      api.patch<Order>(`/orders/${id}/status`, { status, reason }),
    onSettled: invalidate,
  })
}

export function useItemStatusMutation() {
  const invalidate = useInvalidateLive()
  return useMutation({
    mutationFn: ({ orderId, itemId, status }: { orderId: number; itemId: number; status: OrderItemStatus }) =>
      api.patch<Order>(`/orders/${orderId}/items/${itemId}/status`, { status }),
    onSettled: invalidate,
  })
}

export const canCancel = (order: Order) => order.status === 'PENDING' || order.status === 'CONFIRMED'
