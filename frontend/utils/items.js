// Item data access. Demo mode reads sample reports; live mode reads Supabase.
// Reporter identity is never selected: public views must not show who reported an item.
import { supabase, isDemo } from './supabase.js'
import { DEMO_ITEMS } from './demo-data.js'

const COLUMNS = 'id, report_type, item_name, category_id, description, building_id, floor, happened_at, status, created_at, item_photos(path, position)'

const photoUrl = (path) => supabase.storage.from('item-photos').getPublicUrl(path).data.publicUrl

const fromRow = (r) => ({
  id: r.id,
  type: r.report_type,
  name: r.item_name,
  categoryId: r.category_id,
  description: r.description ?? '',
  buildingId: r.building_id,
  floor: r.floor,
  happenedAt: r.happened_at,
  createdAt: r.created_at,
  status: r.status,
  photos: [...(r.item_photos ?? [])].sort((a, b) => a.position - b.position).map((p) => photoUrl(p.path)),
})

// shortcut: loads up to 500 open reports and filters on the device; move filters to SQL if a site passes 500 open reports
export async function listItems() {
  if (isDemo) return DEMO_ITEMS
  const { data, error } = await supabase
    .from('items')
    .select(COLUMNS)
    .in('status', ['active', 'pending_claim'])
    .order('created_at', { ascending: false })
    .limit(500)
  if (error) throw error
  return data.map(fromRow)
}

// null when the item does not exist or is not visible to this user
export async function getItem(id) {
  if (isDemo) return DEMO_ITEMS.find((it) => it.id === id) ?? null
  const { data, error } = await supabase.from('items').select(COLUMNS).eq('id', id).maybeSingle()
  // an id that is not a uuid is simply not found
  if (error?.code === '22P02') return null
  if (error) throw error
  return data && fromRow(data)
}
