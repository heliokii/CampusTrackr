import { Link } from 'react-router'
import { useAuth } from '@components/common/AuthProvider.jsx'

// What the visitor can do with this report. Claiming itself arrives in M4.
export function ItemActions({ item }) {
  const { session } = useAuth()

  if (item.type === 'lost') {
    return (
      <div className="flex flex-col gap-2">
        <p className="font-semibold text-ink">Found something like this?</p>
        <p>Reporting found items opens in the next update. Until then, hand it to the nearest guard desk.</p>
      </div>
    )
  }

  if (item.status === 'pending_claim') {
    return (
      <div className="flex flex-col gap-2">
        <p className="font-semibold text-ink">Someone has claimed this item.</p>
        <p>The finder is checking their proof. If it's yours too, check back soon.</p>
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-3">
      {session ? (
        <p className="font-semibold text-ink">Claiming opens in the next update.</p>
      ) : (
        <Link to={`/auth?next=${encodeURIComponent(`/item/${item.id}`)}`} className="btn btn-primary self-start">
          Sign in to claim
        </Link>
      )}
      <p className="text-[14px] text-muted">
        To claim, you describe something not visible in the photo. The finder sees your proof; your contact details stay hidden.
      </p>
    </div>
  )
}
