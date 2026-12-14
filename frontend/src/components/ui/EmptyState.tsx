import type { ReactNode } from 'react'

type EmptyStateProps = {
  icon?: string
  title: string
  description: string
  action?: ReactNode
}

export function EmptyState({ icon = '—', title, description, action }: EmptyStateProps) {
  return (
    <div className="ui-empty-state">
      <span aria-hidden="true">{icon}</span>
      <h3>{title}</h3>
      <p>{description}</p>
      {action}
    </div>
  )
}
