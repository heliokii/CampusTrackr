// The proposal's ticket. Use it only for data the heading doesn't say: a count, a step, a status, a place.
export function Ticket({ mark, count, children }) {
  return (
    <div className="ticket">
      <span className="ticket-no" aria-hidden="true">
        {mark}
      </span>
      <span className="ticket-meta stamp">
        <span>{children}</span>
        {count != null && <i>{count}</i>}
      </span>
    </div>
  )
}
