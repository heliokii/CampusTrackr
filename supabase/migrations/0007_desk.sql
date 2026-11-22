-- A10: the security desk. Run after 0006_account.sql.
-- Desk staff log surrendered items (a found report filed from the desk account, plus where it is kept), check the
-- proof of a claim, and release the item to its owner, with a record of who released it and to which claim.
-- Staff decide claims and read proofs through is_staff() since 0001 and 0004; this adds the shelf and the release.
-- Make someone desk staff in the SQL editor: update public.profiles set role = 'desk' where id = '<their user id>';

create table public.desk_items (
  item_id uuid primary key references public.items (id) on delete cascade,
  -- where the item is kept: a shelf, box or drawer label
  shelf text not null check (char_length(btrim(shelf)) between 1 and 40),
  logged_by uuid not null default auth.uid() references public.profiles (id),
  logged_at timestamptz not null default now(),
  -- who released it and on which claim; emptied when that account is deleted (the release time stays)
  released_by uuid references public.profiles (id) on delete set null,
  released_at timestamptz,
  claim_id uuid references public.claims (id) on delete set null,
  check (released_at is not null or (released_by is null and claim_id is null))
);
create index desk_items_open_idx on public.desk_items (logged_at desc) where released_at is null;

-- Release to the owner: the latest approved claim on an item that is on a desk shelf. Once only, staff only.
create function public.release_item(item uuid) returns void
language plpgsql security definer set search_path = '' as $$
declare
  approved uuid;
begin
  if not public.is_staff() then
    raise exception 'only desk staff release items' using errcode = '42501';
  end if;
  select c.id into approved from public.claims c
  where c.item_id = item and c.status = 'approved'
  order by c.decided_at desc limit 1;
  if approved is null then
    raise exception 'an item is released only on an approved claim' using errcode = '23514';
  end if;
  update public.desk_items set released_by = auth.uid(), released_at = now(), claim_id = approved
  where item_id = item and released_at is null;
  if not found then
    raise exception 'not on a desk shelf, or released already' using errcode = '23514';
  end if;
  update public.items set status = 'resolved' where id = item;
end $$;

revoke execute on function public.release_item(uuid) from public;
grant execute on function public.release_item(uuid) to authenticated;

-- Row-level security: students never see where items are kept or who handles them
alter table public.desk_items enable row level security;

create policy "desk_items: staff read" on public.desk_items for select to authenticated using (public.is_staff());
create policy "desk_items: staff log found reports" on public.desk_items for insert to authenticated
  with check (
    public.is_staff() and logged_by = auth.uid() and released_at is null
    and exists (select 1 from public.items i where i.id = item_id and i.report_type = 'found')
  );
-- released only through release_item()
revoke all on public.desk_items from anon;
revoke insert, update, delete on public.desk_items from authenticated;
grant insert (item_id, shelf) on public.desk_items to authenticated;
