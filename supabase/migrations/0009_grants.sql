-- Ensure API roles (anon, authenticated) have the exact table/column/function privileges expected by 0001–0008
-- even when migrations ran in a fresh project without default public-schema privileges. Safe to re-run (idempotent).

grant usage on schema public to anon, authenticated;

-- Public lookup tables
grant select on public.buildings, public.categories to anon, authenticated;

-- Items: reporter_id stays hidden at the column level (0003_storage.sql)
grant select (id, report_type, item_name, category_id, description, building_id, floor, happened_at, status, created_at, updated_at)
  on public.items to anon, authenticated;
grant insert on public.items to authenticated;
grant update (item_name, category_id, description, building_id, floor, happened_at, status)
  on public.items to authenticated;

-- Item photos
grant select on public.item_photos to anon, authenticated;
grant insert, delete on public.item_photos to authenticated;

-- Profiles: email never stored here; role stays restricted
grant select on public.profiles to authenticated;
grant update (full_name, avatar_path) on public.profiles to authenticated;

-- Backfill profile rows for any auth user created before 0001_core.sql trigger existed
insert into public.profiles (id, full_name, consent_at)
select
  id,
  left(coalesce(raw_user_meta_data ->> 'full_name', ''), 120),
  case when (raw_user_meta_data ->> 'consent')::boolean then now() end
from auth.users
on conflict (id) do nothing;

-- Claims & notifications
grant select, insert on public.claims to authenticated;
grant update (status, reject_reason, proof_path) on public.claims to authenticated;
grant select on public.notifications to authenticated;
grant update (read_at) on public.notifications to authenticated;

-- Private handover chat
grant select on public.conversations to authenticated;
grant select on public.messages to authenticated;
grant insert (conversation_id, body) on public.messages to authenticated;

-- Security desk
grant select on public.desk_items to authenticated;
grant insert (item_id, shelf) on public.desk_items to authenticated;

-- Helper RPCs
grant execute on function public.is_staff(), public.owns_item(text) to anon, authenticated;
grant execute on function
  public.can_claim(uuid),
  public.can_see_claim(text),
  public.owns_claim(text),
  public.my_items(),
  public.in_conversation(uuid),
  public.release_item(uuid)
to authenticated;
