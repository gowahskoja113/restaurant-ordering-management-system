/** Kiểu dữ liệu của REST API và WebSocket, phải khớp với các DTO trong apps/api. */

export interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
  errors?: Record<string, string>
  timestamp: string
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type RoleName = 'ADMIN' | 'WAITER' | 'KITCHEN'
export type UserStatus = 'ACTIVE' | 'LOCKED'

export interface User {
  id: number
  username: string
  fullName: string
  email: string | null
  phone: string | null
  status: UserStatus
  roles: RoleName[]
  createdAt: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  user: User
}

export type CategoryStatus = 'ACTIVE' | 'INACTIVE'

export interface Category {
  id: number
  name: string
  description: string | null
  status: CategoryStatus
}

export type FoodStatus = 'AVAILABLE' | 'UNAVAILABLE'

export interface Food {
  id: number
  name: string
  description: string | null
  price: number
  imageUrl: string | null
  categoryId: number
  categoryName: string
  status: FoodStatus
  createdAt: string
  updatedAt: string
}

export type TableStatus =
  | 'AVAILABLE'
  | 'OCCUPIED'
  | 'ORDERING'
  | 'FOOD_PREPARING'
  | 'FOOD_READY'
  | 'PAYMENT_REQUESTED'

export interface DiningTable {
  id: number
  tableNumber: string
  capacity: number
  status: TableStatus
  qrUrl: string
  sessionStartedAt: string | null
  createdAt: string
  updatedAt: string
}

export type OrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'PREPARING'
  | 'READY'
  | 'SERVED'
  | 'COMPLETED'
  | 'CANCELLED'

export type OrderItemStatus = 'PENDING' | 'PREPARING' | 'READY' | 'SERVED' | 'CANCELLED'

export interface OrderItem {
  id: number
  foodId: number
  foodName: string
  unitPrice: number
  quantity: number
  lineTotal: number
  note: string | null
  status: OrderItemStatus
}

export interface Order {
  id: number
  orderCode: number
  tableId: number
  tableNumber: string
  status: OrderStatus
  items: OrderItem[]
  totalAmount: number
  note: string | null
  cancelReason: string | null
  createdByName: string | null
  createdAt: string
  updatedAt: string
}

export type RequestType = 'CALL_WAITER' | 'REQUEST_PAYMENT' | 'REQUEST_SUPPORT'
export type RequestStatus = 'PENDING' | 'COMPLETED'

export interface ServiceRequest {
  id: number
  tableId: number
  tableNumber: string
  type: RequestType
  status: RequestStatus
  handledByName: string | null
  handledAt: string | null
  createdAt: string
}

export type PaymentMethod = 'CASH' | 'PAYOS'
export type PaymentStatus = 'PENDING' | 'PAID' | 'CANCELLED'

export interface Payment {
  id: number
  tableNumber: string
  amount: number
  method: PaymentMethod
  status: PaymentStatus
  checkoutUrl: string | null
  qrCode: string | null
  paidAt: string | null
  confirmedByName: string | null
  createdAt: string
}

export interface Bill {
  tableId: number
  tableNumber: string
  startedAt: string
  orders: Order[]
  totalAmount: number
  payable: boolean
  onlinePaymentEnabled: boolean
  pendingPayment: Payment | null
}

export interface GuestTable {
  tableNumber: string
  capacity: number
  occupied: boolean
}

export interface GuestSession {
  sessionToken: string
  tableNumber: string
  status: 'ACTIVE' | 'CLOSED'
  startedAt: string
  orders: Order[]
  totalAmount: number
  pendingRequests: RequestType[]
  onlinePaymentEnabled: boolean
  pendingPayment: Payment | null
}

export type EventType =
  | 'NEW_ORDER'
  | 'ORDER_CONFIRMED'
  | 'ORDER_PREPARING'
  | 'ITEM_READY'
  | 'ORDER_READY'
  | 'ITEM_SERVED'
  | 'ORDER_SERVED'
  | 'ORDER_CANCELLED'
  | 'CALL_WAITER'
  | 'SUPPORT_REQUESTED'
  | 'PAYMENT_REQUESTED'
  | 'REQUEST_COMPLETED'
  | 'PAYMENT_CREATED'
  | 'PAYMENT_CANCELLED'
  | 'PAYMENT_COMPLETED'
  | 'TABLE_UPDATED'

export interface NotificationMessage {
  type: EventType
  message: string
  tableNumber: string
  orderId: number | null
  createdAt: string
}

export interface ReportSummary {
  revenue: number
  paymentCount: number
  orderCount: number
  cancelledOrderCount: number
}

export interface TopFood {
  foodId: number
  foodName: string
  quantity: number
  revenue: number
}

export interface RevenuePoint {
  date: string
  revenue: number
}
