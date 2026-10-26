-- CampusTrackr · M1 core schema (pilot: one campus).
-- No contact data on items: emails live only in Supabase Auth, and profiles hold no email or phone.

create type public.report_type as enum ('lost', 'found');
create type public.item_status as enum ('active', 'pending_claim', 'resolved', 'archived');
create type public.user_role as enum ('student', 'desk', 'admin');

-- One row per auth user, created by trigger on sign-up
create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  full_name text not null default '' check (char_length(full_name) <= 120),
  avatar_path text,
  role public.user_role not null default 'student',
  consent_at timestamptz,
  created_at timestamptz not null default now()
);

-- Seeded from campus-map/batstateu-alangilan.geojson (0002_seed.sql). id matches the GeoJSON building id.
create table public.buildings (
  id text primary key,
  name text not null,
  abbr text not null default '',
  levels smallint not null check (levels between 1 and 30),
  name_verified boolean not null default false
);

create table public.categories (
  id text primary key,
  label text not null,
  position smallint not null default 0
);

create table public.items (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  report_type public.report_type not null,
  item_name text not null check (char_length(item_name) between 2 and 120),
  category_id text not null references public.categories (id),
  description text not null default '' check (char_length(description) <= 2000),
  building_id text not null references public.buildings (id),
  floor smallint not null check (floor >= 1),
  happened_at timestamptz not null default now(),
  status public.item_status not null default 'active',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index items_browse_idx on public.items (status, created_at desc, category_id);
create index items_reporter_idx on public.items (reporter_id);

create table public.item_photos (
  id uuid primary key default gen_random_uuid(),
  item_id uuid not null references public.items (id) on delete cascade,
  path text not null,
  position smallint not null default 0,
  created_at timestamptz not null default now(),
  unique (item_id, position)
);

-- A floor must exist in its building
create function public.check_item_floor() returns trigger
language plpgsql as $$
begin
  if new.floor > (select levels from public.buildings where id = new.building_id) then
    raise exception 'floor % does not exist in building %', new.floor, new.building_id using errcode = '23514';
  end if;
  new.updated_at := now();
  return new;
end $$;

create trigger items_check_floor before insert or update on public.items
for each row execute function public.check_item_floor();

-- Profile row on sign-up; records consent given on the sign-up form
create function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, full_name, consent_at)
  values (
    new.id,
    left(coalesce(new.raw_user_meta_data ->> 'full_name', ''), 120),
    case when (new.raw_user_meta_data ->> 'consent')::boolean then now() end
  );
  return new;
end $$;

create trigger on_auth_user_created after insert on auth.users
for each row execute function public.handle_new_user();

-- Is the signed-in user desk staff or admin?
create function public.is_staff() returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.profiles where id = auth.uid() and role in ('desk', 'admin'))
$$;

-- Row-level security
alter table public.profiles enable row level security;
alter table public.buildings enable row level security;
alter table public.categories enable row level security;
alter table public.items enable row level security;
alter table public.item_photos enable row level security;

create policy "profiles: read own" on public.profiles for select to authenticated using (id = auth.uid());
create policy "profiles: update own name" on public.profiles for update to authenticated
  using (id = auth.uid()) with check (id = auth.uid());
-- role can only be changed by staff tools, never by the user
revoke update on public.profiles from authenticated;
grant update (full_name, avatar_path) on public.profiles to authenticated;

create policy "buildings: public read" on public.buildings for select to anon, authenticated using (true);
create policy "categories: public read" on public.categories for select to anon, authenticated using (true);

create policy "items: public read open reports" on public.items for select to anon, authenticated
  using (status in ('active', 'pending_claim'));
create policy "items: reporters and staff read all their reports" on public.items for select to authenticated
  using (reporter_id = auth.uid() or public.is_staff());
create policy "items: signed-in users report as themselves" on public.items for insert to authenticated
  with check (reporter_id = auth.uid() and status = 'active');
create policy "items: reporters and staff update" on public.items for update to authenticated
  using (reporter_id = auth.uid() or public.is_staff())
  with check (reporter_id = auth.uid() or public.is_staff());
-- reporters can't move a report to another person
revoke update on public.items from authenticated;
grant update (item_name, category_id, description, building_id, floor, happened_at, status) on public.items to authenticated;

create policy "item_photos: read when the item is readable" on public.item_photos for select to anon, authenticated
  using (exists (select 1 from public.items i where i.id = item_id));
create policy "item_photos: reporters add photos" on public.item_photos for insert to authenticated
  with check (exists (select 1 from public.items i where i.id = item_id and i.reporter_id = auth.uid()));
create policy "item_photos: reporters remove photos" on public.item_photos for delete to authenticated
  using (exists (select 1 from public.items i where i.id = item_id and i.reporter_id = auth.uid()));
