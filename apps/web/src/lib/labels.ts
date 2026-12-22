import type {
  OrderItemStatus,
  OrderStatus,
  PaymentMethod,
  PaymentStatus,
  RequestType,
  RoleName,
  TableStatus,
} from '@restaurant/shared'

export type Tone = 'neutral' | 'waiting' | 'working' | 'ready' | 'done' | 'danger'

interface Label {
  text: string
  tone: Tone
}

export const ORDER_STATUS: Record<OrderStatus, Label> = {
  PENDING: { text: 'Chờ bếp nhận', tone: 'waiting' },
  CONFIRMED: { text: 'Bếp đã nhận', tone: 'working' },
  PREPARING: { text: 'Đang làm', tone: 'working' },
  READY: { text: 'Đã xong', tone: 'ready' },
  SERVED: { text: 'Đã phục vụ', tone: 'done' },
  COMPLETED: { text: 'Hoàn tất', tone: 'neutral' },
  CANCELLED: { text: 'Đã hủy', tone: 'danger' },
}

export const ITEM_STATUS: Record<OrderItemStatus, Label> = {
  PENDING: { text: 'Chờ', tone: 'waiting' },
  PREPARING: { text: 'Đang làm', tone: 'working' },
  READY: { text: 'Đã xong', tone: 'ready' },
  SERVED: { text: 'Đã phục vụ', tone: 'done' },
  CANCELLED: { text: 'Đã hủy', tone: 'danger' },
}

export const TABLE_STATUS: Record<TableStatus, Label> = {
  AVAILABLE: { text: 'Trống', tone: 'neutral' },
  OCCUPIED: { text: 'Có khách', tone: 'done' },
  ORDERING: { text: 'Vừa gọi món', tone: 'waiting' },
  FOOD_PREPARING: { text: 'Bếp đang làm', tone: 'working' },
  FOOD_READY: { text: 'Có món xong', tone: 'ready' },
  PAYMENT_REQUESTED: { text: 'Chờ thanh toán', tone: 'danger' },
}

export const PAYMENT_STATUS: Record<PaymentStatus, Label> = {
  PENDING: { text: 'Đang chờ', tone: 'waiting' },
  PAID: { text: 'Đã thanh toán', tone: 'done' },
  CANCELLED: { text: 'Đã hủy', tone: 'danger' },
}

export const PAYMENT_METHOD: Record<PaymentMethod, string> = {
  CASH: 'Tiền mặt',
  PAYOS: 'Chuyển khoản QR',
}

export const REQUEST_TYPE: Record<RequestType, string> = {
  CALL_WAITER: 'Gọi nhân viên',
  REQUEST_PAYMENT: 'Yêu cầu thanh toán',
  REQUEST_SUPPORT: 'Cần hỗ trợ',
}

export const ROLE: Record<RoleName, string> = {
  ADMIN: 'Quản trị',
  WAITER: 'Phục vụ',
  KITCHEN: 'Bếp',
}
