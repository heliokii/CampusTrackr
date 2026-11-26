-- A return can close the owner's lost reports with it. Run after 0010_return_confirmation.sql.
-- confirm_return() takes the caller's own active lost reports; they wait here and close only when the return resolves.

-- A table of its own, closed to the API roles, so the other side never learns what was ticked.
-- item_id has no foreign key on purpose: a second one would make PostgREST see another conversations-items link
-- and refuse the app's items(...) embed on conversations as ambiguous.
create table public.return_closes (
  claim_id uuid not null references public.conversations (claim_id) on delete cascade,
  item_id uuid not null,
  primary key (claim_id, item_id)
);
alter table public.return_closes enable row level security;
revoke all on public.return_closes from anon, authenticated;

-- dropped first: a second signature beside the old one would make confirm_return(claim_id) ambiguous
drop function public.confirm_return(uuid);

-- Confirms the caller's side. True when that closed the report.
create function public.confirm_return(claim_id uuid, lost_item_ids uuid[] default '{}') returns boolean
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
  -- anything that isn't the caller's own active lost report is ignored
  insert into public.return_closes (claim_id, item_id)
  select conv.claim_id, i.id from public.items i
  where i.id = any (lost_item_ids) and i.report_type = 'lost' and i.status = 'active' and public.owns_item(i.id::text);

  if (case when finder then conv.owner_confirmed_at else conv.finder_confirmed_at end) is null then
    insert into public.notifications (user_id, kind, item_id, claim_id)
    values (case when finder then conv.owner_id else conv.finder_id end, 'return_confirmed', conv.item_id, conv.claim_id);
    return false;
  end if;

  update public.items set status = 'resolved' where id = conv.item_id;
  update public.items i set status = 'resolved' from public.return_closes r
  where r.claim_id = conv.claim_id and i.id = r.item_id and i.status = 'active';
  delete from public.return_closes r where r.claim_id = conv.claim_id;
  insert into public.notifications (user_id, kind, item_id, claim_id)
  values (conv.finder_id, 'returned', conv.item_id, conv.claim_id), (conv.owner_id, 'returned', conv.item_id, conv.claim_id);
  return true;
end $$;

-- Takes the caller's confirmation, and what they ticked, back while the report is still open.
create or replace function public.withdraw_return(claim_id uuid) returns void
language plpgsql security definer set search_path = '' as $$
declare
  conv public.conversations := public.open_return(withdraw_return.claim_id);
begin
  update public.conversations c set
    finder_confirmed_at = case when auth.uid() = conv.finder_id then null else c.finder_confirmed_at end,
    owner_confirmed_at = case when auth.uid() = conv.owner_id then null else c.owner_confirmed_at end
  where c.claim_id = conv.claim_id;
  delete from public.return_closes r where r.claim_id = conv.claim_id and public.owns_item(r.item_id::text);
end $$;

revoke execute on function public.confirm_return(uuid, uuid[]) from public, anon, authenticated;
grant execute on function public.confirm_return(uuid, uuid[]) to authenticated;
