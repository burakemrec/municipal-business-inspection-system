import { useId } from 'react'
import type { TextareaHTMLAttributes } from 'react'
import './ui.css'

type TextareaProps = TextareaHTMLAttributes<HTMLTextAreaElement> & {
  label: string
  error?: string
  hint?: string
}

export function Textarea({ label, error, hint, id, required, className = '', ...props }: TextareaProps) {
  const generatedId = useId()
  const textareaId = id ?? props.name ?? generatedId
  const helpId = `${textareaId}-help`
  return (
    <label className={`ui-field ${className}`.trim()} htmlFor={textareaId}>
      <span className="ui-label">{label}{required && <em aria-hidden="true"> *</em>}</span>
      <textarea id={textareaId} required={required} aria-invalid={Boolean(error)}
        aria-describedby={error || hint ? helpId : undefined} {...props} />
      {(error || hint) && <small id={helpId} className={error ? 'ui-error' : ''} aria-live="polite">{error ?? hint}</small>}
    </label>
  )
}
