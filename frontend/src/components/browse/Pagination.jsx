import { ChevronLeft, ChevronRight } from 'lucide-react'

const two = (n) => String(n).padStart(2, '0')

export function Pagination({ pages, current, onPage }) {
  if (pages < 2) return null
  return (
    <nav aria-label="Result pages" className="mt-8 flex items-center justify-center gap-4">
      <button type="button" className="btn btn-secondary" disabled={current === 1} onClick={() => onPage(current - 1)}>
        <ChevronLeft size={18} strokeWidth={2} aria-hidden="true" /> Newer
      </button>
      <span className="stamp text-ink" aria-live="polite">
        <span className="sr-only">Page </span>
        {two(current)} / {two(pages)}
      </span>
      <button type="button" className="btn btn-secondary" disabled={current === pages} onClick={() => onPage(current + 1)}>
        Older <ChevronRight size={18} strokeWidth={2} aria-hidden="true" />
      </button>
    </nav>
  )
}
