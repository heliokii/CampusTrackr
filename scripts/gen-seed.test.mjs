import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { buildSeed, sqlText } from './gen-seed.mjs'
import { CATEGORIES } from '../frontend/utils/categories.js'

test('sqlText escapes single quotes', () => {
  assert.equal(sqlText("Ralph's"), "'Ralph''s'")
})

test('seed covers all 17 buildings and every category', () => {
  const fc = JSON.parse(readFileSync(new URL('../campus-map/batstateu-alangilan.geojson', import.meta.url), 'utf8'))
  const sql = buildSeed(fc, CATEGORIES)
  assert.equal((sql.match(/^ {2}\('(cics|ceafa|ssc|rgr|gym|bldg-\d\d)'/gm) ?? []).length, 17)
  assert.match(sql, /\('cics', 'CICS Building', 'CICS', 5, true\)/)
  assert.match(sql, /\('bldg-01', 'Building 01', '', 6, false\)/)
  for (const c of CATEGORIES) assert.ok(sql.includes(`('${c.id}',`), c.id)
})

test('committed 0002_seed.sql is up to date', () => {
  const fc = JSON.parse(readFileSync(new URL('../campus-map/batstateu-alangilan.geojson', import.meta.url), 'utf8'))
  const committed = readFileSync(new URL('../supabase/migrations/0002_seed.sql', import.meta.url), 'utf8')
  assert.equal(committed.replaceAll('\r\n', '\n'), buildSeed(fc, CATEGORIES), 'run npm run gen:seed')
})

test('a bad building id is rejected', () => {
  const fc = { features: [{ properties: { kind: 'building', id: "x'; drop table items; --", name: 'X', levels: 1 } }] }
  assert.throws(() => buildSeed(fc, []), /bad building/)
})
