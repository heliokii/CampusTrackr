import { isDemo } from '@utils/supabase.js'

// Shown while the app runs without a backend, so sample reports are never mistaken for real ones.
export function DemoNotice({ children }) {
  if (!isDemo) return null
  return (
    <aside className="my-6 flex flex-col gap-1 rounded-lg bg-tint px-4 py-3 sm:flex-row sm:items-baseline sm:gap-4" aria-label="Demo data">
      <span className="stamp shrink-0 text-accent-ink">Demo data</span>
      <p className="text-[14px] text-text">
        {children ?? 'These sample reports are made up so you can try the app. Real reports appear once the backend is connected.'}
      </p>
    </aside>
  )
}
