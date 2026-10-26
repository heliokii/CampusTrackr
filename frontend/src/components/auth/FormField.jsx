import { CircleAlert } from 'lucide-react'

// Label above, helper or error below, error linked for screen readers.
export function FormField({ id, label, help, error, ...input }) {
  const describedBy = [help && `${id}-help`, error && `${id}-error`].filter(Boolean).join(' ') || undefined
  return (
    <div>
      <label htmlFor={id} className="field-label">
        {label}
      </label>
      <input id={id} name={id} className="input" aria-invalid={error ? true : undefined} aria-describedby={describedBy} {...input} />
      {help && (
        <span id={`${id}-help`} className="field-help">
          {help}
        </span>
      )}
      {error && (
        <span id={`${id}-error`} className="field-error">
          <CircleAlert size={16} strokeWidth={2} className="mt-0.5 shrink-0" aria-hidden="true" />
          {error}
        </span>
      )}
    </div>
  )
}
