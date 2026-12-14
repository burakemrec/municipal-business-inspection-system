import { useEffect, useId, useRef } from 'react'
import type { ReactNode } from 'react'
import { Button } from './Button'
import './ui.css'

type ModalProps = {
  open: boolean
  title: string
  children: ReactNode
  confirmLabel?: string
  confirmVariant?: 'primary' | 'danger'
  isConfirming?: boolean
  onClose: () => void
  onConfirm: () => void
}

export function Modal({
  open,
  title,
  children,
  confirmLabel = 'Onayla',
  confirmVariant = 'primary',
  isConfirming = false,
  onClose,
  onConfirm,
}: ModalProps) {
  const titleId = useId()
  const descriptionId = useId()
  const cancelButtonRef = useRef<HTMLButtonElement>(null)
  const modalRef = useRef<HTMLElement>(null)

  useEffect(() => {
    if (!open) return

    const previousFocus = document.activeElement as HTMLElement | null
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !isConfirming) onClose()
      if (event.key !== 'Tab') return

      const focusable = Array.from(
        modalRef.current?.querySelectorAll<HTMLElement>(
          'button:not(:disabled), [href], input:not(:disabled), select:not(:disabled), textarea:not(:disabled), [tabindex]:not([tabindex="-1"])',
        ) ?? [],
      )
      if (focusable.length === 0) return

      const first = focusable[0]
      const last = focusable[focusable.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }

    document.addEventListener('keydown', handleKeyDown)
    document.body.classList.add('modal-open')
    cancelButtonRef.current?.focus()

    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      document.body.classList.remove('modal-open')
      previousFocus?.focus()
    }
  }, [isConfirming, onClose, open])

  if (!open) return null

  return (
    <div className="ui-modal-backdrop" onMouseDown={(event) => {
      if (event.target === event.currentTarget && !isConfirming) onClose()
    }}>
      <section ref={modalRef} className="ui-modal" role="dialog" aria-modal="true"
        aria-labelledby={titleId} aria-describedby={descriptionId}>
        <div className="ui-modal-header">
          <h2 id={titleId}>{title}</h2>
          <button className="ui-modal-close" type="button" onClick={onClose}
            disabled={isConfirming} aria-label="Pencereyi kapat">×</button>
        </div>
        <div className="ui-modal-content" id={descriptionId}>{children}</div>
        <div className="ui-modal-actions">
          <Button ref={cancelButtonRef} type="button" variant="secondary"
            disabled={isConfirming} onClick={onClose}>Vazgeç</Button>
          <Button type="button" variant={confirmVariant}
            isLoading={isConfirming} onClick={onConfirm}>{confirmLabel}</Button>
        </div>
      </section>
    </div>
  )
}
