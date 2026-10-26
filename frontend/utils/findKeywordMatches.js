// Keyword matching: lowercase words, drop stopwords, fold simple plurals, count overlap.
// Used for search on Browse and for "possible matches" after a report.
const STOPWORDS = new Set(
  ('a an and are at be by for from has have i in is it its my near of on or our the this that to was were with ' +
    'lost found left forgot forgotten someone somewhere yesterday today please help item thing color colour')
    .split(' '),
)

// shortcut: English plurals only (glasses, batteries, boxes, keys); add a real stemmer if Filipino search lands
function fold(w) {
  if (w.length < 4) return w
  if (/(ss|x|ch|sh)es$/.test(w)) return w.slice(0, -2)
  if (/[^aeiou]ies$/.test(w)) return w.slice(0, -3) + 'y'
  if (/[^su]s$/.test(w) && !w.endsWith('is')) return w.slice(0, -1)
  return w
}

const words = (text = '') =>
  [...new Set(text.toLowerCase().normalize('NFKD').replace(/[̀-ͯ]/g, '').split(/[^a-z0-9]+/))].filter(
    (w) => w && !STOPWORDS.has(w),
  )

// Folded words, for matching only ("keys" and "key" meet; "cics" becomes "cic" on both sides)
export const tokenize = (text) => [...new Set(words(text).map(fold))]

// Which query words appear in the text, as the user typed them (lowercased)
export function matchWords(query, text) {
  const have = new Set(tokenize(text))
  return words(query).filter((w) => have.has(fold(w)))
}

// Items with at least one matching word, best first. Score = share of query words found.
export function findKeywordMatches(query, items, textOf = (it) => `${it.name} ${it.description}`) {
  const wanted = tokenize(query)
  if (!wanted.length) return []
  return items
    .map((item) => {
      const matched = matchWords(query, textOf(item))
      return { item, matched, score: matched.length / wanted.length }
    })
    .filter((r) => r.matched.length)
    .sort((a, b) => b.score - a.score)
}
