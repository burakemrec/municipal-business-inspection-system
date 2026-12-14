type LoadingProps = {
  label?: string
  variant?: 'inline' | 'panel'
}

export function Loading({ label = 'Yükleniyor…', variant = 'panel' }: LoadingProps) {
  return (
    <div className={`ui-loading ui-loading-${variant}`} role="status" aria-live="polite">
      <span className="ui-spinner" aria-hidden="true" />
      <span>{label}</span>
    </div>
  )
}
