// Filters and ranks items on the device. Same path for demo data, live data and (later) the offline cache.
import { findKeywordMatches } from './findKeywordMatches.js'

export const PAGE_SIZE = 12

export function searchItems(items, { q = '', type = '', category = '', building = '', floor = '' } = {}) {
  const pool = items.filter(
    (it) =>
      (!type || it.type === type) &&
      (!category || it.categoryId === category) &&
      (!building || it.buildingId === building) &&
      (!floor || it.floor === Number(floor)),
  )
  const newest = (a, b) => new Date(b.createdAt) - new Date(a.createdAt)
  if (!q.trim()) return [...pool].sort(newest).map((item) => ({ item, matched: [] }))
  // equal scores keep the newest report first
  return findKeywordMatches(q, [...pool].sort(newest)).map(({ item, matched }) => ({ item, matched }))
}

export function paginate(list, page) {
  const pages = Math.max(1, Math.ceil(list.length / PAGE_SIZE))
  const current = Math.min(Math.max(1, Number(page) || 1), pages)
  return { pages, current, slice: list.slice((current - 1) * PAGE_SIZE, current * PAGE_SIZE) }
}
