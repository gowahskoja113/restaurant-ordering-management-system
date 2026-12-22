import type { ApiResponse } from '@restaurant/shared'
import axios, { type AxiosRequestConfig } from 'axios'
import { useAuthStore } from '../stores/auth.ts'

const http = axios.create({
  baseURL: '/api',
  timeout: 20_000,
  // ?status=A&status=B thay vì status[]=A
  paramsSerializer: { indexes: null },
})

http.interceptors.request.use((config) => {
  const token = useAuthStore.getState().token
  if (token && !config.url?.startsWith('/guest')) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(undefined, (error: unknown) => {
  if (axios.isAxiosError(error) && error.response?.status === 401 && useAuthStore.getState().token) {
    useAuthStore.getState().clear()
  }
  return Promise.reject(error)
})

async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await http.request<ApiResponse<T>>(config)
  return response.data.data
}

type Params = Record<string, unknown>

export const api = {
  get: <T>(url: string, params?: Params) => request<T>({ method: 'GET', url, params }),
  post: <T>(url: string, data?: unknown) => request<T>({ method: 'POST', url, data }),
  put: <T>(url: string, data?: unknown) => request<T>({ method: 'PUT', url, data }),
  patch: <T>(url: string, data?: unknown) => request<T>({ method: 'PATCH', url, data }),
  delete: <T>(url: string) => request<T>({ method: 'DELETE', url }),
}

export function getErrorStatus(error: unknown) {
  return axios.isAxiosError(error) ? error.response?.status : undefined
}

export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiResponse<null>>(error)) {
    const body = error.response?.data
    if (body?.errors) return Object.values(body.errors).join('. ')
    if (body?.message) return body.message
    if (!error.response) return 'Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.'
  }
  return 'Có lỗi xảy ra, vui lòng thử lại.'
}
