-- A3: report photos in storage, and reporter privacy at the column level.
-- Run after 0001_core.sql and 0002_seed.sql.

-- Reporters are never identified in public. The API roles read every items column except reporter_id;
-- row-level policies still compare reporter_id (policy conditions aren't column-checked), and anything
-- else that needs "is this mine?" asks owns_item().
revoke select on public.items from anon, authenticated;
grant select (id, report_type, item_name, category_id, description, building_id, floor, happened_at, status, created_at, updated_at)
  on public.items to anon, authenticated;

-- True when the signed-in person reported the item. Takes text so storage paths can be checked directly:
-- anything that isn't a uuid is simply not theirs.
create function public.owns_item(item text) returns boolean
language plpgsql stable security definer set search_path = public as $$
begin
  return exists (select 1 from public.items where id = item::uuid and reporter_id = auth.uid());
exception when invalid_text_representation then
  return false;
end $$;
revoke execute on function public.owns_item(text) from public;
grant execute on function public.owns_item(text) to anon, authenticated;

-- The photo policies looked up reporter_id themselves, which the column grant above now forbids
drop policy "item_photos: reporters add photos" on public.item_photos;
drop policy "item_photos: reporters remove photos" on public.item_photos;
create policy "item_photos: reporters add photos" on public.item_photos for insert to authenticated
  with check (public.owns_item(item_id::text));
create policy "item_photos: reporters remove photos" on public.item_photos for delete to authenticated
  using (public.owns_item(item_id::text));

-- Report photos: readable by link (reports are public), WebP only (the app compresses on the phone), 5 MB at most.
-- Files live at <item id>/<position>.webp and only that item's reporter can add or remove them. Nobody can list the bucket.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('item-photos', 'item-photos', true, 5242880, array['image/webp'])
on conflict (id) do update
  set public = excluded.public, file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;

create policy "item-photos: reporters upload" on storage.objects for insert to authenticated
  with check (bucket_id = 'item-photos' and public.owns_item((storage.foldername(name))[1]));
create policy "item-photos: reporters delete" on storage.objects for delete to authenticated
  using (bucket_id = 'item-photos' and public.owns_item((storage.foldername(name))[1]));
