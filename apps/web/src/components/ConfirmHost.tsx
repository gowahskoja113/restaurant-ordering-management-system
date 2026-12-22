import { useState } from 'react'
import { closeConfirm, useConfirmStore } from '../stores/confirm.ts'
import { Button } from './Button.tsx'
import { Modal } from './Modal.tsx'

/** Đặt một lần ở gốc app; mở bằng askConfirm(). */
export function ConfirmHost() {
  const options = useConfirmStore((state) => state.options)
  const [input, setInput] = useState('')
  if (!options) return null

  const close = (value: string | null) => {
    setInput('')
    closeConfirm(value)
  }

  return (
    <Modal
      title={options.title}
      onClose={() => close(null)}
      footer={
        <>
          <Button variant="secondary" onClick={() => close(null)}>
            Quay lại
          </Button>
          <Button variant={options.danger ? 'danger' : 'primary'} onClick={() => close(input.trim())}>
            {options.confirmLabel}
          </Button>
        </>
      }
    >
      {options.description && <p className="text-muted">{options.description}</p>}
      {options.inputLabel && (
        <label className="mt-4 block text-sm font-medium">
          {options.inputLabel}
          <input
            className="field mt-1.5"
            value={input}
            maxLength={255}
            onChange={(event) => setInput(event.target.value)}
          />
        </label>
      )}
    </Modal>
  )
}
