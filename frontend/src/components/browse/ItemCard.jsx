import { Link } from 'react-router'
import { buildingById } from '@utils/buildings.js'
import { placeShort, relativeTime } from '@utils/format.js'
import { StatusTag } from '@components/ui/StatusTag.jsx'
import { MatchReason } from '@components/ui/MatchReason.jsx'
import { ItemPhoto } from '@components/item-details/ItemPhoto.jsx'

export function ItemCard({ item, matched, from }) {
  return (
    <Link
      to={`/item/${item.id}`}
      state={{ from }}
      className="card group flex h-full flex-col overflow-hidden text-text no-underline transition-[border-color] duration-150 hover:border-ink"
    >
      <ItemPhoto item={item} />
      <div className="flex flex-1 flex-col gap-2 p-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <StatusTag type={item.type} />
          {item.status === 'pending_claim' && <span className="chip">Claim pending</span>}
        </div>
        <h3 className="text-[18px] leading-tight font-bold tracking-[-0.01em] [font-stretch:104%]">{item.name}</h3>
        <p className="stamp text-muted">
          {placeShort(buildingById(item.buildingId), item.floor)} · <time dateTime={item.createdAt}>{relativeTime(item.createdAt)}</time>
        </p>
        <MatchReason words={matched} />
      </div>
    </Link>
  )
}
