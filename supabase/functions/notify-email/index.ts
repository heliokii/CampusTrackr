// Emails a notification to the one person it is for. Called by a Supabase Database Webhook on
// public.notifications INSERT (written by the claim triggers in 0004_claims.sql and by confirm_return in 0010).
//
// Addresses never leave the server: the app has no other student's email, and the EmailJS keys live in
// function secrets, not in the app. Setup steps: CampusTrackr-Project-Documentation.md, section 17.3.
//
// Secrets: WEBHOOK_SECRET, EMAILJS_SERVICE_ID, EMAILJS_PUBLIC_KEY, EMAILJS_PRIVATE_KEY,
// EMAILJS_TEMPLATE_CLAIM_RECEIVED, EMAILJS_TEMPLATE_CLAIM_APPROVED, EMAILJS_TEMPLATE_CLAIM_REJECTED,
// EMAILJS_TEMPLATE_RETURN_CONFIRMED, EMAILJS_TEMPLATE_RETURNED.
// SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are provided by the platform.
import { createClient } from 'npm:@supabase/supabase-js@2'

type Kind = 'claim_received' | 'claim_approved' | 'claim_rejected' | 'return_confirmed' | 'returned'

const env = (name: string) => Deno.env.get(name) ?? ''
const admin = createClient(env('SUPABASE_URL'), env('SUPABASE_SERVICE_ROLE_KEY'))

const TEMPLATES: Record<Kind, string> = {
  claim_received: env('EMAILJS_TEMPLATE_CLAIM_RECEIVED'),
  claim_approved: env('EMAILJS_TEMPLATE_CLAIM_APPROVED'),
  claim_rejected: env('EMAILJS_TEMPLATE_CLAIM_REJECTED'),
  return_confirmed: env('EMAILJS_TEMPLATE_RETURN_CONFIRMED'),
  returned: env('EMAILJS_TEMPLATE_RETURNED'),
}

// The app's bell says the same (data/Notifications.kt). Never the other person's name.
const MESSAGES: Record<Kind, (item: string, other: string) => string> = {
  claim_received: (item) => `Someone claimed ${item}. Open CampusTrackr to check their proof.`,
  claim_approved: (item) => `Your claim on ${item} was approved. Open CampusTrackr to plan the handover.`,
  claim_rejected: (item) => `Your claim on ${item} wasn't approved.`,
  // placeholder wording for both: the team's copy is an open item (CLAUDE.md section 11)
  return_confirmed: (item, other) => `[PLACEHOLDER] The ${other} confirmed the return of ${item}. Open CampusTrackr to confirm too.`,
  returned: (item) => `[PLACEHOLDER] Both sides confirmed the return of ${item}.`,
}

Deno.serve(async (req) => {
  // only the database webhook knows this header
  if (!env('WEBHOOK_SECRET') || req.headers.get('x-webhook-secret') !== env('WEBHOOK_SECRET')) {
    return new Response('forbidden', { status: 403 })
  }
  const { type, record } = await req.json()
  if (type !== 'INSERT' || !record) return new Response('ignored', { status: 200 })

  const kind = record.kind as Kind
  const template = TEMPLATES[kind]
  // a template the team hasn't made yet (section 11) means no email, not an error
  if (!template) return new Response(`no template for ${kind}`, { status: 200 })

  const [{ data: user, error: userError }, { data: item }, { data: claim }] = await Promise.all([
    admin.auth.admin.getUserById(record.user_id),
    admin.from('items').select('item_name').eq('id', record.item_id).maybeSingle(),
    record.claim_id
      ? admin.from('claims').select('reject_reason, claimant_id').eq('id', record.claim_id).maybeSingle()
      : Promise.resolve({ data: null }),
  ])
  const email = user?.user?.email
  if (userError || !email) return new Response('no address', { status: 200 })

  const itemName = item?.item_name ?? 'your report'
  // the claimant is the owner, so an email to them is about the finder
  const other = claim ? (claim.claimant_id === record.user_id ? 'finder' : 'owner') : 'other person'
  const response = await fetch('https://api.emailjs.com/api/v1.0/email/send', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      service_id: env('EMAILJS_SERVICE_ID'),
      template_id: template,
      user_id: env('EMAILJS_PUBLIC_KEY'),
      accessToken: env('EMAILJS_PRIVATE_KEY'),
      template_params: {
        to_email: email,
        item_name: itemName,
        message: MESSAGES[kind](itemName, other),
        reason: claim?.reject_reason ?? '',
      },
    }),
  })
  // a failed send is logged by the platform; the notification is still in the app
  return new Response(response.ok ? 'sent' : await response.text(), { status: response.ok ? 200 : 502 })
})
