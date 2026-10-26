import { Fragment } from 'react'

// The item's identity card: orange luggage tag for found items, ink tag for lost reports.
export function FoundTag({ type = 'found', rows, className = '' }) {
  return (
    <div className={`found-tag ${type === 'lost' ? 'found-tag-lost' : ''} ${className}`}>
      <dl>
        {rows.map(([term, value]) => (
          <Fragment key={term}>
            <dt>{term}</dt>
            <dd>{value}</dd>
          </Fragment>
        ))}
      </dl>
    </div>
  )
}
