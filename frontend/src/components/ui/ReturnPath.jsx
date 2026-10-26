import { RETURN_STEPS } from '@utils/returnPath.js'

// Reported → Claimed → Approved → Returned. Dashed until done; Returned turns orange.
export function ReturnPath({ step }) {
  return (
    <ol className="return-path" aria-label="Return path">
      {RETURN_STEPS.map((label, i) => {
        const n = i + 1
        const state = n < step ? 'done' : n === step ? 'current' : 'todo'
        return (
          <li key={label} data-state={state} aria-current={state === 'current' ? 'step' : undefined}>
            <span className="rp-dot" aria-hidden="true">
              {n}
            </span>
            <span className="rp-label">
              {label}
              {state === 'done' && <span className="sr-only"> (done)</span>}
              {state === 'todo' && <span className="sr-only"> (not yet)</span>}
            </span>
          </li>
        )
      })}
    </ol>
  )
}
