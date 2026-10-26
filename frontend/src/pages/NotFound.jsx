import { Link } from 'react-router'
import { Ticket } from '@components/ui/Ticket.jsx'

export function NotFound({ what = 'page' }) {
  return (
    <div className="wrap py-12 sm:py-20">
      <title>Not found · CampusTrackr</title>
      <Ticket mark="?">Error 404</Ticket>
      <h1 className="page-title mt-5">This {what} went missing</h1>
      <p className="lead mt-3">
        {what === 'report'
          ? 'The report may have been closed after the item went home, or the link is incomplete.'
          : 'The link may be old or mistyped.'}
      </p>
      <Link to="/browse" className="btn btn-primary mt-8">
        Back to browse
      </Link>
    </div>
  )
}
