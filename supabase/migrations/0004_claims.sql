-- A4: claims with proof, notifications, private proof photos.
-- Run after 0003_storage.sql.
-- A claim is a student saying "this found item is mine", with a detail not visible in the photo. Only the
-- claimant, the item's reporter and desk staff ever see it. One pending claim per item at a time.

create type public.claim_status as enum ('pending', 'approved', 'rejected');
create type public.notification_kind as enum ('claim_received', 'claim_approved', 'claim_rejected');

create table public.claims (
  id uuid primary key default gen_random_uuid(),
  item_id uuid not null references public.items (id) on delete cascade,
  claimant_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  proof text not null check (char_length(proof) between 10 and 2000),
  -- <claim id>/0.webp in the proofs bucket, set by the claimant once the photo is up
  proof_path text,
  status public.claim_status not null default 'pending',
  reject_reason text check (char_length(reject_reason) <= 500),
  created_at timestamptz not null default now(),
  decided_at timestamptz
);
create index claims_item_idx on public.claims (item_id);
create index claims_claimant_idx on public.claims (claimant_id, created_at desc);
-- one claim at a time: the finder checks one proof, then the item reopens or moves on
create unique index claims_one_pending_idx on public.claims (item_id) where status = 'pending';

-- Notifications carry no text, only what happened to which item: the app writes the words, so nothing
-- personal is stored twice. The email function (supabase/functions/notify-email) reads them too.
create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles (id) on delete cascade,
  kind public.notification_kind not null,
  item_id uuid not null references public.items (id) on delete cascade,
  claim_id uuid references public.claims (id) on delete cascade,
  read_at timestamptz,
  created_at timestamptz not null default now()
);
create index notifications_user_idx on public.notifications (user_id, created_at desc);

-- May the signed-in person claim this item? A found report, open, and not their own.
create function public.can_claim(item uuid) returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.items i
    where i.id = item and i.report_type = 'found' and i.status = 'active' and i.reporter_id <> auth.uid()
  )
$$;

-- Claimant, the item's reporter or desk staff. Takes text so storage paths can be checked directly.
create function public.can_see_claim(claim text) returns boolean
language plpgsql stable security definer set search_path = '' as $$
begin
  return exists (
    select 1 from public.claims c
    where c.id = claim::uuid and (c.claimant_id = auth.uid() or public.owns_item(c.item_id::text) or public.is_staff())
  );
exception when invalid_text_representation then
  return false;
end $$;

-- The claimant of a claim that is still pending (they may add its proof photo).
create function public.owns_claim(claim text) returns boolean
language plpgsql stable security definer set search_path = '' as $$
begin
  return exists (select 1 from public.claims c where c.id = claim::uuid and c.claimant_id = auth.uid() and c.status = 'pending');
exception when invalid_text_representation then
  return false;
end $$;

-- "My reports": everything the signed-in person reported, any status. reporter_id is unreadable through
-- the API since 0003, so this is the way in; it only ever returns the caller's own rows.
create function public.my_items() returns setof public.items
language sql stable security definer set search_path = '' as $$
  select * from public.items where reporter_id = auth.uid() order by created_at desc
$$;

revoke execute on function public.can_claim(uuid), public.can_see_claim(text), public.owns_claim(text), public.my_items() from public;
grant execute on function public.can_claim(uuid), public.can_see_claim(text), public.owns_claim(text), public.my_items() to authenticated;

-- Claims can't be rewritten: a decision is made once by the finder or the desk, and the claimant may only
-- attach their proof photo, once, under the claim's own folder.
create function public.guard_claim_update() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  if new.status is distinct from old.status then
    if old.status <> 'pending' or new.status = 'pending' then
      raise exception 'a claim is decided once' using errcode = '23514';
    end if;
    if not (public.owns_item(old.item_id::text) or public.is_staff()) then
      raise exception 'only the finder or the desk decides a claim' using errcode = '42501';
    end if;
    new.decided_at := now();
  end if;
  if new.reject_reason is distinct from old.reject_reason and new.status <> 'rejected' then
    raise exception 'a reason only goes with a rejection' using errcode = '23514';
  end if;
  if new.proof_path is distinct from old.proof_path
     and (old.claimant_id <> auth.uid() or old.proof_path is not null or new.proof_path not like old.id::text || '/%') then
    raise exception 'only the claimant adds the proof photo, once' using errcode = '42501';
  end if;
  return new;
end $$;

create trigger claims_guard_update before update on public.claims
for each row execute function public.guard_claim_update();

-- A claim holds the item (pending_claim); a rejection reopens it; an approval keeps it held until the handover
-- (A5 marks it returned). Each step tells the other side.
create function public.on_claim_change() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  if tg_op = 'INSERT' then
    update public.items set status = 'pending_claim' where id = new.item_id;
    insert into public.notifications (user_id, kind, item_id, claim_id)
    select reporter_id, 'claim_received', new.item_id, new.id from public.items where id = new.item_id;
  elsif new.status is distinct from old.status then
    if new.status = 'rejected' then
      update public.items set status = 'active' where id = new.item_id and status = 'pending_claim';
    end if;
    insert into public.notifications (user_id, kind, item_id, claim_id)
    values (
      new.claimant_id,
      case new.status when 'approved' then 'claim_approved'::public.notification_kind else 'claim_rejected'::public.notification_kind end,
      new.item_id,
      new.id
    );
  end if;
  return null;
end $$;

create trigger claims_after_change after insert or update on public.claims
for each row execute function public.on_claim_change();

-- Row-level security
alter table public.claims enable row level security;
alter table public.notifications enable row level security;

create policy "claims: claimant, reporter and staff read" on public.claims for select to authenticated
  using (claimant_id = auth.uid() or public.owns_item(item_id::text) or public.is_staff());
create policy "claims: claim an open found item as yourself" on public.claims for insert to authenticated
  with check (claimant_id = auth.uid() and status = 'pending' and proof_path is null and public.can_claim(item_id));
-- what each side may change is narrowed by guard_claim_update
create policy "claims: reporter, staff or claimant update" on public.claims for update to authenticated
  using (public.owns_item(item_id::text) or public.is_staff() or (claimant_id = auth.uid() and status = 'pending'));
revoke all on public.claims from anon;
revoke update, delete on public.claims from authenticated;
grant update (status, reject_reason, proof_path) on public.claims to authenticated;

create policy "notifications: read own" on public.notifications for select to authenticated
  using (user_id = auth.uid());
create policy "notifications: mark own read" on public.notifications for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
-- written only by the claim triggers
revoke all on public.notifications from anon;
revoke insert, update, delete on public.notifications from authenticated;
grant update (read_at) on public.notifications to authenticated;

-- New notifications reach the app as they happen (Realtime respects the policies above)
alter publication supabase_realtime add table public.notifications;

-- Proof photos: private. The claimant uploads <claim id>/0.webp while the claim is pending; the claimant,
-- the item's reporter and desk staff can read it through short-lived signed links.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('proofs', 'proofs', false, 5242880, array['image/webp'])
on conflict (id) do update
  set public = excluded.public, file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;

create policy "proofs: claimant uploads" on storage.objects for insert to authenticated
  with check (bucket_id = 'proofs' and public.owns_claim((storage.foldername(name))[1]));
create policy "proofs: claimant, reporter and staff read" on storage.objects for select to authenticated
  using (bucket_id = 'proofs' and public.can_see_claim((storage.foldername(name))[1]));
