-- A11: deleting an account. Run after 0007_desk.sql.
-- The delete-account Edge Function removes a student's files, then their auth user; profiles, reports, claims,
-- notifications and chats follow by cascade (0001 to 0005). This keeps the other side's items right when a claim
-- disappears that way: a pending or approved claim held its item, so the item opens to claims again.

create function public.on_claim_deleted() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  if old.status in ('pending', 'approved') then
    update public.items set status = 'active' where id = old.item_id and status = 'pending_claim';
  end if;
  return null;
end $$;

create trigger claims_after_delete after delete on public.claims
for each row execute function public.on_claim_deleted();
