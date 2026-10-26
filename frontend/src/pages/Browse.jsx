import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router'
import { Search, SlidersHorizontal } from 'lucide-react'
import { listItems } from '@utils/items.js'
import { searchItems, paginate } from '@utils/search.js'
import { Ticket } from '@components/ui/Ticket.jsx'
import { DemoNotice } from '@components/common/DemoNotice.jsx'
import { SearchBar } from '@components/browse/SearchBar.jsx'
import { Filters } from '@components/browse/Filters.jsx'
import { ItemCard } from '@components/browse/ItemCard.jsx'
import { Pagination } from '@components/browse/Pagination.jsx'

const TYPES = [
  ['', 'All reports'],
  ['found', 'Found'],
  ['lost', 'Lost'],
]
const FILTER_KEYS = ['q', 'type', 'category', 'building', 'floor']

export function Browse() {
  const [params, setParams] = useSearchParams()
  const filters = Object.fromEntries(FILTER_KEYS.map((k) => [k, params.get(k) ?? '']))
  const [text, setText] = useState(filters.q)
  const [data, setData] = useState({ status: 'loading', items: [] })
  const [filtersOpen, setFiltersOpen] = useState(false)
  const resultsHeading = useRef(null)

  const load = useCallback(() => {
    setData((d) => ({ ...d, status: 'loading' }))
    listItems()
      .then((items) => setData({ status: 'ready', items }))
      .catch(() => setData({ status: 'error', items: [] }))
  }, [])
  useEffect(load, [load])

  // keep the box in step with the URL when the user goes back or forward
  useEffect(() => setText(filters.q), [filters.q])

  const query = params.toString()
  // filters is rebuilt from the URL each render, so the query string is the real dependency
  const results = useMemo(() => searchItems(data.items, filters), [data.items, query])
  const { pages, current, slice } = paginate(results, params.get('page'))

  // floor counts ignore the floor filter itself
  const floorCounts = useMemo(() => {
    const counts = {}
    for (const { item } of searchItems(data.items, { ...filters, floor: '' })) counts[item.floor] = (counts[item.floor] ?? 0) + 1
    return counts
  }, [data.items, query])

  function set(key, value) {
    setParams(
      (prev) => {
        const next = new URLSearchParams(prev)
        if (value) next.set(key, value)
        else next.delete(key)
        if (key !== 'page') next.delete('page')
        if (key === 'building') next.delete('floor')
        return next
      },
      { replace: key === 'q' },
    )
  }

  function goToPage(page) {
    set('page', page > 1 ? String(page) : '')
    resultsHeading.current?.focus()
  }

  const active = ['category', 'building', 'floor'].filter((k) => filters[k]).length
  const anyFilter = active || filters.q || filters.type

  return (
    <div className="wrap py-8 sm:py-12">
      <title>Browse lost and found · CampusTrackr</title>
      <Ticket mark={<Search size={20} strokeWidth={2.4} />} count={data.status === 'ready' ? data.items.length : '—'}>
        Open reports · Alangilan
      </Ticket>
      <h1 className="page-title mt-5">Lost and found</h1>
      <p className="lead mt-3">Search in plain words. Every report shows the building and floor where it happened.</p>

      <DemoNotice />

      <div className="mt-6">
        <SearchBar
          value={text}
          onChange={(v) => {
            setText(v)
            set('q', v)
          }}
        />
      </div>

      <div className="mt-4 flex flex-wrap items-center gap-2">
        {TYPES.map(([value, label]) => (
          <button key={label} type="button" className="pill" aria-pressed={filters.type === value} onClick={() => set('type', value)}>
            {label}
          </button>
        ))}
        <button
          type="button"
          className="pill lg:hidden"
          aria-expanded={filtersOpen}
          aria-controls="filters"
          onClick={() => setFiltersOpen((o) => !o)}
        >
          <SlidersHorizontal size={16} strokeWidth={2} aria-hidden="true" />
          More filters{active ? <span className="tabular-nums"> · {active}</span> : null}
        </button>
      </div>

      <div className="mt-8 grid gap-8 lg:grid-cols-[260px_minmax(0,1fr)]">
        <div id="filters" className={`${filtersOpen ? 'block' : 'hidden'} lg:block`}>
          <Filters
            category={filters.category}
            building={filters.building}
            floor={filters.floor}
            floorCounts={floorCounts}
            onChange={set}
          />
        </div>

        <section aria-labelledby="results-h">
          <div className="mb-4 flex min-h-11 items-center justify-between gap-4">
            <h2 id="results-h" ref={resultsHeading} tabIndex={-1} className="stamp text-muted outline-none" aria-live="polite">
              {data.status === 'ready' ? `${results.length} ${results.length === 1 ? 'report' : 'reports'}` : 'Reports'}
            </h2>
            {anyFilter ? (
              <button type="button" className="btn btn-secondary" onClick={() => setParams({})}>
                Clear filters
              </button>
            ) : null}
          </div>

          {data.status === 'loading' && (
            <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-2 xl:grid-cols-3" aria-label="Loading reports">
              {Array.from({ length: 6 }, (_, i) => (
                <li key={i} className="card overflow-hidden">
                  <div className="skeleton aspect-[4/3] rounded-none" />
                  <div className="flex flex-col gap-2 p-4">
                    <div className="skeleton h-6 w-16" />
                    <div className="skeleton h-5 w-3/4" />
                    <div className="skeleton h-4 w-1/2" />
                  </div>
                </li>
              ))}
            </ul>
          )}

          {data.status === 'error' && (
            <div className="rounded-lg bg-tint p-6" role="alert">
              <p className="font-semibold text-ink">Couldn't load reports.</p>
              <p className="mt-1">Check your connection and try again.</p>
              <button type="button" className="btn btn-primary mt-4" onClick={load}>
                Try again
              </button>
            </div>
          )}

          {data.status === 'ready' && results.length === 0 && (
            <div className="rounded-lg border-[1.5px] border-dashed border-line p-6">
              <p className="font-semibold text-ink">Nothing matches yet.</p>
              <p className="mt-1">Try other words, or fewer filters. New reports come in all day.</p>
            </div>
          )}

          {data.status === 'ready' && results.length > 0 && (
            <ul className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
              {slice.map(({ item, matched }) => (
                <li key={item.id}>
                  <ItemCard item={item} matched={matched} from={`?${params}`} />
                </li>
              ))}
            </ul>
          )}

          <Pagination pages={pages} current={current} onPage={goToPage} />
        </section>
      </div>
    </div>
  )
}
