import { useId } from 'react'
import type { InputHTMLAttributes } from 'react'
import './ui.css'

type InputProps = InputHTMLAttributes<HTMLInputElement> & {
  label: string
  error?: string
  hint?: string
}

export function Input({ label, error, hint, id, required, className = '', ...props }: InputProps) {
  const generatedId = useId()
  const inputId = id ?? props.name ?? generatedId
  const helpId = `${inputId}-help`
  return (
    <label className={`ui-field ${className}`.trim()} htmlFor={inputId}>
      <span className="ui-label">{label}{required && <em aria-hidden="true"> *</em>}</span>
      <input id={inputId} required={required} aria-invalid={Boolean(error)}
        aria-describedby={error || hint ? helpId : undefined} {...props} />
      {(error || hint) && <small id={helpId} className={error ? 'ui-error' : ''} aria-live="polite">{error ?? hint}</small>}
    </label>
  )
}
