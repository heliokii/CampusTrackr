import { CATEGORIES } from '@utils/categories.js'
import { BUILDINGS, buildingById } from '@utils/buildings.js'
import { FloorPicker } from '@components/ui/FloorPicker.jsx'

// Category, building and floor. Values live in the URL, so a filtered view can be shared or reloaded.
export function Filters({ category, building, floor, floorCounts, onChange }) {
  const picked = buildingById(building)
  return (
    <div className="flex flex-col gap-5">
      <div>
        <label htmlFor="f-category" className="field-label">
          Category
        </label>
        <select id="f-category" className="input" value={category} onChange={(e) => onChange('category', e.target.value)}>
          <option value="">All categories</option>
          {CATEGORIES.map((c) => (
            <option key={c.id} value={c.id}>
              {c.label}
            </option>
          ))}
        </select>
      </div>
      <div>
        <label htmlFor="f-building" className="field-label">
          Building
        </label>
        <select id="f-building" className="input" value={building} onChange={(e) => onChange('building', e.target.value)}>
          <option value="">All buildings</option>
          {BUILDINGS.map((b) => (
            <option key={b.id} value={b.id}>
              {b.name}
              {b.abbr && b.abbr !== b.name ? ` (${b.abbr})` : ''}
            </option>
          ))}
        </select>
      </div>
      {picked?.levels > 1 && (
        <div>
          <p className="field-label" id="f-floor-label">
            Floor
          </p>
          <FloorPicker
            levels={picked.levels}
            value={floor ? Number(floor) : null}
            counts={floorCounts}
            label={`Floor in ${picked.name}`}
            onChange={(f) => onChange('floor', f ? String(f) : '')}
          />
        </div>
      )}
    </div>
  )
}
