// Buildings of the pilot campus, read from the OpenStreetMap GeoJSON (the single source of building data).
import raw from '../../campus-map/batstateu-alangilan.geojson?raw'

export const BUILDINGS = JSON.parse(raw)
  .features.filter((f) => f.properties.kind === 'building')
  .map(({ properties: p }) => ({
    id: p.id,
    name: p.name.replace(' (name needed)', ''),
    abbr: p.abbr || '',
    levels: p.levels,
    named: p.name_verified,
  }))
  // named buildings first, then "Building 01", "Building 02", ...
  .sort((a, b) => (a.named === b.named ? a.name.localeCompare(b.name, 'en', { numeric: true }) : a.named ? -1 : 1))

export const buildingById = (id) => BUILDINGS.find((b) => b.id === id)
