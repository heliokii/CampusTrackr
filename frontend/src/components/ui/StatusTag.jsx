// Small tag on item cards: orange for found, ink for lost. The word always says which.
export function StatusTag({ type }) {
  return <span className={`status-tag status-tag-${type}`}>{type === 'found' ? 'Found' : 'Lost'}</span>
}
