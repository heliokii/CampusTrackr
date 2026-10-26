import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { ArrowLeft, Tag } from 'lucide-react'
import { getItem } from '@utils/items.js'
import { buildingById } from '@utils/buildings.js'
import { categoryLabel } from '@utils/categories.js'
import { formatWhen, placeLong, placeShort, relativeTime } from '@utils/format.js'
import { returnStep, STATUS_TEXT } from '@utils/returnPath.js'
import { Ticket } from '@components/ui/Ticket.jsx'
import { FoundTag } from '@components/ui/FoundTag.jsx'
import { ReturnPath } from '@components/ui/ReturnPath.jsx'
import { DemoNotice } from '@components/common/DemoNotice.jsx'
import { ItemPhoto } from '@components/item-details/ItemPhoto.jsx'
import { ItemActions } from '@components/item-details/ItemActions.jsx'
import { NotFound } from './NotFound.jsx'

export function ItemDetails() {
  const { id } = useParams()
  const location = useLocation()
  const [data, setData] = useState({ status: 'loading', item: null })

  useEffect(() => {
    let current = true
    setData({ status: 'loading', item: null })
    getItem(id)
      .then((item) => current && setData({ status: item ? 'ready' : 'missing', item }))
      .catch(() => current && setData({ status: 'error', item: null }))
    return () => {
      current = false
    }
  }, [id])

  const back = (
    <Link to={`/browse${location.state?.from ?? ''}`} className="inline-flex min-h-11 items-center gap-2 font-semibold text-ink">
      <ArrowLeft size={18} strokeWidth={2} aria-hidden="true" /> Back to results
    </Link>
  )

  if (data.status === 'missing') return <NotFound what="report" />

  if (data.status !== 'ready') {
    return (
      <div className="wrap py-8 sm:py-12">
        {back}
        {data.status === 'error' ? (
          <div className="mt-6 rounded-lg bg-tint p-6" role="alert">
            <p className="font-semibold text-ink">Couldn't load this report.</p>
            <p className="mt-1">Check your connection and reload the page.</p>
          </div>
        ) : (
          <div className="mt-6 grid gap-8 lg:grid-cols-[7fr_5fr]" aria-label="Loading report">
            <div className="skeleton aspect-[4/3]" />
            <div className="skeleton h-56" />
          </div>
        )}
      </div>
    )
  }

  const { item } = data
  const building = buildingById(item.buildingId)

  return (
    <article className="wrap py-8 sm:py-12">
      <title>{`${item.name} · CampusTrackr`}</title>
      {back}
      <div className="mt-4">
        <Ticket mark={<Tag size={20} strokeWidth={2.4} />} count={relativeTime(item.createdAt)}>
          {item.type === 'found' ? 'Found' : 'Lost'} · {placeShort(building, item.floor)}
        </Ticket>
      </div>
      <h1 className="page-title mt-5">{item.name}</h1>

      <DemoNotice>This is a made-up sample report.</DemoNotice>

      <div className="mt-6 grid items-start gap-8 lg:grid-cols-[7fr_5fr]">
        <ItemPhoto item={item} large className="rounded-lg" />
        <div className="flex flex-col gap-8">
          <FoundTag
            type={item.type}
            rows={[
              ['Category', categoryLabel(item.categoryId)],
              ['Where', placeLong(building, item.floor)],
              ['When', <time key="when" dateTime={item.happenedAt}>{formatWhen(item.happenedAt)}</time>],
              ['Status', item.type === 'found' ? STATUS_TEXT[item.status] : 'Still missing'],
            ]}
          />
          <ItemActions item={item} />
        </div>
      </div>

      {item.type === 'found' && (
        <section aria-labelledby="path-h" className="rule-dashed mt-12 pt-8">
          <h2 id="path-h" className="mb-6 text-[20px] font-bold [font-stretch:104%]">
            On its way back
          </h2>
          <ReturnPath step={returnStep(item.status)} />
        </section>
      )}

      <section aria-labelledby="desc-h" className="rule-dashed mt-12 pt-8">
        <h2 id="desc-h" className="text-[20px] font-bold [font-stretch:104%]">
          Description
        </h2>
        <p className="mt-3 max-w-[64ch] text-[17.5px] leading-relaxed">{item.description || 'No description given.'}</p>
        <p className="stamp mt-4 text-muted">Reported by a verified student</p>
      </section>
    </article>
  )
}
