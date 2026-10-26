import { test } from 'node:test'
import assert from 'node:assert/strict'
import { tokenize, matchWords, findKeywordMatches } from './findKeywordMatches.js'
import { searchItems, paginate, PAGE_SIZE } from './search.js'
import { returnStep } from './returnPath.js'
import { ordinal, placeShort, placeLong, relativeTime } from './format.js'

test('tokenize drops stopwords, punctuation and simple plurals', () => {
  assert.deepEqual(tokenize('Lost my BLACK Tumblers near the black lobby!'), ['black', 'tumbler', 'lobby'])
  assert.deepEqual(tokenize('glasses boxes keys bus batteries watches cases'), ['glass', 'box', 'key', 'bus', 'battery', 'watch', 'case'])
  assert.deepEqual(tokenize('glass campus iris'), ['glass', 'campus', 'iris'])
  assert.deepEqual(tokenize(''), [])
})

test('matchWords returns the query words found in the text, as typed', () => {
  assert.deepEqual(matchWords('black tumbler', 'Vacuum tumbler, black'), ['black', 'tumbler'])
  assert.deepEqual(matchWords('CICS keys', 'Key ring found at the CICS lobby'), ['cics', 'keys'])
  assert.deepEqual(matchWords('water bottle', 'Vacuum tumbler, black'), [])
})

test('findKeywordMatches ranks by share of query words', () => {
  const items = [
    { id: 1, name: 'Blue umbrella', description: '' },
    { id: 2, name: 'Black umbrella', description: 'wooden handle' },
    { id: 3, name: 'Calculator', description: '' },
  ]
  const r = findKeywordMatches('black umbrella', items)
  assert.deepEqual(r.map((x) => x.item.id), [2, 1])
  assert.equal(r[0].score, 1)
  assert.deepEqual(findKeywordMatches('the', items), [])
})

test('searchItems filters by type, building and floor, newest first', () => {
  const items = [
    { id: 'a', type: 'found', categoryId: 'keys', buildingId: 'cics', floor: 3, name: 'Keys', description: '', createdAt: '2026-10-01' },
    { id: 'b', type: 'lost', categoryId: 'keys', buildingId: 'cics', floor: 3, name: 'Keys', description: '', createdAt: '2026-10-03' },
    { id: 'c', type: 'found', categoryId: 'bags', buildingId: 'gym', floor: 1, name: 'Bag', description: '', createdAt: '2026-10-02' },
  ]
  assert.deepEqual(searchItems(items).map((r) => r.item.id), ['b', 'c', 'a'])
  assert.deepEqual(searchItems(items, { type: 'found' }).map((r) => r.item.id), ['c', 'a'])
  assert.deepEqual(searchItems(items, { building: 'cics', floor: '3' }).map((r) => r.item.id), ['b', 'a'])
  assert.deepEqual(searchItems(items, { q: 'keys' }).map((r) => r.item.id), ['b', 'a'])
})

test('paginate clamps the page', () => {
  const list = Array.from({ length: PAGE_SIZE + 1 }, (_, i) => i)
  assert.deepEqual(paginate(list, 2), { pages: 2, current: 2, slice: [PAGE_SIZE] })
  assert.equal(paginate(list, 99).current, 2)
  assert.equal(paginate([], 'x').pages, 1)
})

test('returnStep maps statuses to the four steps', () => {
  assert.equal(returnStep('active'), 1)
  assert.equal(returnStep('pending_claim'), 2)
  assert.equal(returnStep('pending_claim', 'approved'), 3)
  assert.equal(returnStep('resolved', 'approved'), 4)
})

test('format helpers', () => {
  assert.deepEqual([1, 2, 3, 4, 11, 12, 13, 21, 22].map(ordinal), ['1st', '2nd', '3rd', '4th', '11th', '12th', '13th', '21st', '22nd'])
  const cics = { name: 'CICS Building', abbr: 'CICS', levels: 5 }
  const gym = { name: 'Sparta Gymnasium', abbr: 'GYM', levels: 1 }
  assert.equal(placeShort(cics, 3), 'CICS · 3F')
  assert.equal(placeLong(cics, 3), 'CICS Building, 3rd floor')
  assert.equal(placeLong(gym, 1), 'Sparta Gymnasium')
  const now = Date.parse('2026-10-27T12:00:00Z')
  assert.equal(relativeTime('2026-10-27T10:00:00Z', now), '2 hours ago')
  assert.equal(relativeTime('2026-10-26T12:00:00Z', now), 'yesterday')
})

test('safeNext only allows same-site paths', async () => {
  const { safeNext } = await import('./safeNext.js')
  assert.equal(safeNext('/item/abc?x=1'), '/item/abc?x=1')
  for (const bad of ['https://evil.example', '//evil.example', String.raw`/\evil.example`, 'javascript:alert(1)', '', null]) {
    assert.equal(safeNext(bad), '/browse')
  }
})
