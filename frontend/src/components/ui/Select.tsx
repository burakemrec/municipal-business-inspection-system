import { useId } from 'react'
import type { SelectHTMLAttributes } from 'react'
import './ui.css'

type SelectProps = SelectHTMLAttributes<HTMLSelectElement> & {
  label: string
  error?: string
}

export function Select({ label, error, id, required, children, className = '', ...props }: SelectProps) {
  const generatedId = useId()
  const selectId = id ?? props.name ?? generatedId
  const helpId = `${selectId}-help`
  return (
    <label className={`ui-field ${className}`.trim()} htmlFor={selectId}>
      <span className="ui-label">{label}{required && <em aria-hidden="true"> *</em>}</span>
      <select id={selectId} required={required} aria-invalid={Boolean(error)}
        aria-describedby={error ? helpId : undefined} {...props}>{children}</select>
      {error && <small id={helpId} className="ui-error" aria-live="polite">{error}</small>}
    </label>
  )
}
