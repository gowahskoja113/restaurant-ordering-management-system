import { create } from 'zustand'

interface ConfirmOptions {
  title: string
  description?: string
  confirmLabel: string
  danger?: boolean
  /** Hiện thêm ô nhập (ví dụ lý do hủy). */
  inputLabel?: string
}

interface ConfirmState {
  options: ConfirmOptions | null
  resolve: ((value: string | null) => void) | null
}

export const useConfirmStore = create<ConfirmState>()(() => ({ options: null, resolve: null }))

/** Trả về nội dung ô nhập (chuỗi rỗng nếu không có) khi đồng ý, null khi bỏ qua. */
export function askConfirm(options: ConfirmOptions) {
  useConfirmStore.getState().resolve?.(null)
  return new Promise<string | null>((resolve) => useConfirmStore.setState({ options, resolve }))
}

export function closeConfirm(value: string | null) {
  useConfirmStore.getState().resolve?.(value)
  useConfirmStore.setState({ options: null, resolve: null })
}
