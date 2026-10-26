import { CircleAlert } from 'lucide-react'

// Form-level message, announced when it appears.
export function FormError({ children }) {
  if (!children) return null
  return (
    <p role="alert" className="field-error rounded-md bg-tint px-3 py-2">
      <CircleAlert size={16} strokeWidth={2} className="mt-0.5 shrink-0" aria-hidden="true" />
      {children}
    </p>
  )
}
