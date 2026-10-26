// Why a result matched the search. Keyword hits now; "Same meaning" arrives with semantic search (M8).
export function MatchReason({ words }) {
  if (!words.length) return null
  return (
    <span className="chip max-w-full self-start overflow-hidden text-ellipsis">
      Exact {words.length > 1 ? 'words' : 'word'} · {words.join(', ')}
    </span>
  )
}
