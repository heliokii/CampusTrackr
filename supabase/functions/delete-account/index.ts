// Deletes the signed-in student's account and everything in it (A11; Google Play's account deletion rule and the
// right to erasure under RA 10173). The app calls it from Account with the person's own session.
//
// Files first (Storage keeps no foreign keys): their profile photo, their reports' photos, and the proof photos on
// their claims and on claims made on their reports. Then the auth user, which removes the profile, reports, claims,
// notifications and chats by cascade; 0008_deletion.sql reopens items their claims were holding.
// Desk accounts are refused: the reports they logged are items on a shelf, so the campus admin handles those.
//
// Deploy: supabase functions deploy delete-account (JWT verification stays on).
// SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are provided by the platform.
import { createClient } from 'npm:@supabase/supabase-js@2'

const env = (name: string) => Deno.env.get(name) ?? ''
const admin = createClient(env('SUPABASE_URL'), env('SUPABASE_SERVICE_ROLE_KEY'))

const reply = (status: number, body: string) => new Response(body, { status })

async function removeAll(bucket: string, paths: string[]) {
  for (let i = 0; i < paths.length; i += 100) {
    const { error } = await admin.storage.from(bucket).remove(paths.slice(i, i + 100))
    if (error) throw error
  }
}

Deno.serve(async (req) => {
  if (req.method !== 'POST') return reply(405, 'use POST')
  const token = (req.headers.get('Authorization') ?? '').replace(/^Bearer\s+/i, '')
  const { data, error } = await admin.auth.getUser(token)
  if (error || !data.user) return reply(401, 'sign in first')
  const uid = data.user.id

  try {
    const { data: profile } = await admin.from('profiles').select('role').eq('id', uid).maybeSingle()
    if (profile && profile.role !== 'student') return reply(409, 'desk and admin accounts are removed by the campus admin')

    const { data: items, error: itemsError } = await admin.from('items').select('id').eq('reporter_id', uid)
    if (itemsError) throw itemsError
    const itemIds = (items ?? []).map((i) => i.id as string)

    const { data: photos, error: photosError } = itemIds.length
      ? await admin.from('item_photos').select('path').in('item_id', itemIds)
      : { data: [], error: null }
    if (photosError) throw photosError

    const { data: mine, error: mineError } = await admin.from('claims').select('proof_path').eq('claimant_id', uid)
    if (mineError) throw mineError
    const { data: onTheirs, error: theirsError } = itemIds.length
      ? await admin.from('claims').select('proof_path').in('item_id', itemIds)
      : { data: [], error: null }
    if (theirsError) throw theirsError
    const proofs = [...(mine ?? []), ...(onTheirs ?? [])].map((c) => c.proof_path as string | null).filter((p): p is string => !!p)

    await removeAll('item-photos', (photos ?? []).map((p) => p.path as string))
    await removeAll('proofs', proofs)
    await removeAll('avatars', [`${uid}/avatar.webp`])

    const { error: deleteError } = await admin.auth.admin.deleteUser(uid)
    if (deleteError) throw deleteError
    return reply(200, 'deleted')
  } catch (e) {
    console.error('delete-account', uid, e)
    return reply(500, 'could not delete the account')
  }
})
