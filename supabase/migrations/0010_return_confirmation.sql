-- A return closes only when both the finder and the owner confirm it. Run after 0009_grants.sql.
-- Each side's confirmation is a time on the chat, written only by confirm_return() and withdraw_return(). The first
-- one tells the other side and leaves the report pending_claim; the second resolves it and tells both.

alter type public.notification_kind add value if not exists 'return_confirmed';
alter type public.notification_kind add value if not exists 'returned';

-- no grant to the API roles: 0005 revoked update on conversations
alter table public.conversations add column finder_confirmed_at timestamptz;
alter table public.conversations add column owner_confirmed_at timestamptz;

-- The caller's open handover, locked so two confirmations can't pass each other. Used only by the functions below.
create function public.open_return(claim uuid) returns public.conversations
language plpgsql security definer set search_path = '' as $$
declare
  conv public.conversations;
  report public.item_status;
begin
  select c.* into conv from public.conversations c
  join public.claims cl on cl.id = c.claim_id and cl.status = 'approved'
  where c.claim_id = claim and auth.uid() in (c.finder_id, c.owner_id)
  for update of c;
  if not found then
    raise exception 'only the finder and the owner of an approved claim' using errcode = '42501';
  end if;
  select i.status into report from public.items i where i.id = conv.item_id for update;
  if report = 'resolved' then
    raise exception 'this report is returned already' using errcode = '23514';
  end if;
  return conv;
end $$;

-- Confirms the caller's side. True when that closed the report.
create function public.confirm_return(claim_id uuid) returns boolean
language plpgsql security definer set search_path = '' as $$
declare
  conv public.conversations := public.open_return(confirm_return.claim_id);
  finder boolean := auth.uid() = conv.finder_id;
begin
  if (case when finder then conv.finder_confirmed_at else conv.owner_confirmed_at end) is not null then
    return false;
  end if;
  update public.conversations c set
    finder_confirmed_at = case when finder then now() else c.finder_confirmed_at end,
    owner_confirmed_at = case when finder then c.owner_confirmed_at else now() end
  where c.claim_id = conv.claim_id;

  if (case when finder then conv.owner_confirmed_at else conv.finder_confirmed_at end) is null then
    insert into public.notifications (user_id, kind, item_id, claim_id)
    values (case when finder then conv.owner_id else conv.finder_id end, 'return_confirmed', conv.item_id, conv.claim_id);
    return false;
  end if;

  update public.items set status = 'resolved' where id = conv.item_id;
  insert into public.notifications (user_id, kind, item_id, claim_id)
  values (conv.finder_id, 'returned', conv.item_id, conv.claim_id), (conv.owner_id, 'returned', conv.item_id, conv.claim_id);
  return true;
end $$;

-- Takes the caller's confirmation back while the report is still open.
create function public.withdraw_return(claim_id uuid) returns void
language plpgsql security definer set search_path = '' as $$
declare
  conv public.conversations := public.open_return(withdraw_return.claim_id);
begin
  update public.conversations c set
    finder_confirmed_at = case when auth.uid() = conv.finder_id then null else c.finder_confirmed_at end,
    owner_confirmed_at = case when auth.uid() = conv.owner_id then null else c.owner_confirmed_at end
  where c.claim_id = conv.claim_id;
end $$;

revoke execute on function public.open_return(uuid), public.confirm_return(uuid), public.withdraw_return(uuid)
  from public, anon, authenticated;
grant execute on function public.confirm_return(uuid), public.withdraw_return(uuid) to authenticated;

-- The reporter update policy (0001) would still let a finder close a handover alone. With an approved claim,
-- a student's direct update can't resolve the report; confirm_return and release_item run as the owner and can.
create function public.guard_item_return() returns trigger
language plpgsql set search_path = '' as $$
begin
  if current_user = 'authenticated' and not public.is_staff()
     and exists (select 1 from public.claims c where c.item_id = new.id and c.status = 'approved') then
    raise exception 'a handover closes when both sides confirm' using errcode = '42501';
  end if;
  return new;
end $$;

create trigger items_guard_return before update of status on public.items
for each row when (new.status = 'resolved' and old.status <> 'resolved') execute function public.guard_item_return();
