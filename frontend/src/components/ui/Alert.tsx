import type { ReactNode } from 'react'

type AlertProps = {
  tone?: 'info' | 'success' | 'warning' | 'danger'
  title?: string
  children: ReactNode
}

export function Alert({ tone = 'info', title, children }: AlertProps) {
  return (
    <div className={`ui-alert ui-alert-${tone}`} role={tone === 'danger' ? 'alert' : 'status'}>
      <span className="ui-alert-icon" aria-hidden="true">
        {tone === 'success' ? '✓' : tone === 'warning' ? '!' : tone === 'danger' ? '×' : 'i'}
      </span>
      <div>{title && <strong>{title}</strong>}<p>{children}</p></div>
    </div>
  )
}
