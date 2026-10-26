// Display helpers. All times shown in Asia/Manila.
const SUFFIX = { one: 'st', two: 'nd', few: 'rd', other: 'th' }
const plural = new Intl.PluralRules('en', { type: 'ordinal' })

export const ordinal = (n) => `${n}${SUFFIX[plural.select(n)]}`

const whenFmt = new Intl.DateTimeFormat('en-PH', {
  timeZone: 'Asia/Manila',
  month: 'short',
  day: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
})
export const formatWhen = (iso) => whenFmt.format(new Date(iso))

const rel = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })
const STEPS = [
  [60, 'second'],
  [60, 'minute'],
  [24, 'hour'],
  [7, 'day'],
  [4.35, 'week'],
  [12, 'month'],
  [Infinity, 'year'],
]
export function relativeTime(iso, now = Date.now()) {
  let value = (new Date(iso).getTime() - now) / 1000
  for (const [size, unit] of STEPS) {
    if (Math.abs(value) < size) return rel.format(Math.round(value), unit)
    value /= size
  }
}

// "CICS · 3F" for cards; "CICS Building, 3rd floor" for full sentences
export const placeShort = (building, floor) => [building?.abbr || building?.name, floor && `${floor}F`].filter(Boolean).join(' · ')
export const placeLong = (building, floor) =>
  [building?.name, floor && building?.levels > 1 && `${ordinal(floor)} floor`].filter(Boolean).join(', ')
