-- "Confirm it too" no longer lingers after the sender undoes or the return completes. Run after 0012_realtime.sql.
-- Both functions are 0011's with one delete added each; replacing them keeps their grants.

-- Confirms the caller's side. True when that closed the report.
create or replace function public.confirm_return(claim_id uuid, lost_item_ids uuid[] default '{}') returns boolean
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
  -- nobody is left to "confirm it too"
  delete from public.notifications n where n.claim_id = conv.claim_id and n.kind = 'return_confirmed';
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
  -- the one this caller's confirmation sent to the other side; one the caller received stays
  delete from public.notifications n
  where n.claim_id = conv.claim_id and n.kind = 'return_confirmed'
    and n.user_id = case when auth.uid() = conv.finder_id then conv.owner_id else conv.finder_id end;
end $$;
