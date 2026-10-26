import { Search, X } from 'lucide-react'

// The proposal's search field: ink edge, 16px radius, query in semibold ink.
export function SearchBar({ value, onChange }) {
  return (
    <form role="search" onSubmit={(e) => e.preventDefault()} className="relative">
      <label htmlFor="q" className="sr-only">
        Search reports
      </label>
      <Search className="pointer-events-none absolute top-1/2 left-[18px] -translate-y-1/2 text-ink" size={20} strokeWidth={2.2} aria-hidden="true" />
      <input
        id="q"
        type="search"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder="Describe it: color, brand, where you last had it"
        autoComplete="off"
        enterKeyHint="search"
        className="min-h-14 w-full rounded-search border-[1.5px] border-ink bg-page py-3 pr-14 pl-[50px] text-[17px] font-semibold text-ink placeholder:font-normal placeholder:text-muted [&::-webkit-search-cancel-button]:hidden"
      />
      {value && (
        <button
          type="button"
          onClick={() => onChange('')}
          className="absolute top-1/2 right-2 grid size-11 -translate-y-1/2 place-items-center rounded-md text-muted transition-colors duration-150 hover:bg-tint hover:text-ink"
          aria-label="Clear search"
        >
          <X size={20} strokeWidth={2} aria-hidden="true" />
        </button>
      )}
    </form>
  )
}
