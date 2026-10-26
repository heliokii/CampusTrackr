import { ordinal } from '@utils/format.js'

// Skewed floor slabs, top floor first. value null means all floors.
export function FloorPicker({ levels, value, onChange, counts = {}, label = 'Floor' }) {
  const floors = Array.from({ length: levels }, (_, i) => levels - i)
  return (
    <div role="group" aria-label={label} className="flex max-w-[240px] flex-col gap-1">
      {floors.map((f) => (
        <button
          key={f}
          type="button"
          className="floor-btn"
          aria-pressed={value === f}
          aria-label={`${ordinal(f)} floor${counts[f] ? `, ${counts[f]} reports` : ''}`}
          onClick={() => onChange(value === f ? null : f)}
        >
          <span>{f}F</span>
          {counts[f] > 0 && <span className="tabular-nums">{counts[f]}</span>}
        </button>
      ))}
      {levels > 1 && (
        <button type="button" className="floor-btn floor-btn-all" aria-pressed={value == null} onClick={() => onChange(null)}>
          <span>All floors</span>
        </button>
      )}
    </div>
  )
}
