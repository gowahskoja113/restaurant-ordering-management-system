import { useId, type ReactNode } from 'react'
import { Button } from './Button.tsx'
import { Modal } from './Modal.tsx'

interface Props {
  title: string
  submitLabel: string
  submitting: boolean
  onSubmit: (form: FormData) => void
  onClose: () => void
  children: ReactNode
}

export function FormModal({ title, submitLabel, submitting, onSubmit, onClose, children }: Props) {
  const id = useId()
  return (
    <Modal
      title={title}
      onClose={onClose}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Bỏ qua
          </Button>
          <Button type="submit" form={id} loading={submitting}>
            {submitLabel}
          </Button>
        </>
      }
    >
      <form
        id={id}
        className="space-y-4 [&_label]:block [&_label]:text-sm [&_label]:font-medium"
        onSubmit={(event) => {
          event.preventDefault()
          onSubmit(new FormData(event.currentTarget))
        }}
      >
        {children}
      </form>
    </Modal>
  )
}
