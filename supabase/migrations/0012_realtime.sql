-- #12: the app hears about claims and handovers as they change, so screens update themselves.
-- Run after 0010_return_confirmation.sql (it needs only the tables from 0001 to 0005).
-- Realtime applies each table's row policies, so nobody hears about a row they can't read.
-- items is left out on purpose: Realtime may not apply column grants, which would send items.reporter_id to
-- anyone listening. The app polls reports every 30 s on Browse instead. Don't switch items on in the dashboard.
-- A table already published (switched on in the dashboard) is skipped.
do $$
declare t text;
begin
  foreach t in array array['claims', 'conversations'] loop
    if not exists (
      select 1 from pg_publication_tables where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = t
    ) then
      execute format('alter publication supabase_realtime add table public.%I', t);
    end if;
  end loop;
end $$;
