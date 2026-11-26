-- #12: the app hears about reports, claims and handovers as they change, so screens update themselves.
-- Run after 0010_return_confirmation.sql (it needs only the tables from 0001 to 0005).
-- Realtime applies each table's row policies and column grants, so nobody hears about a row they can't read
-- and items.reporter_id stays unsent. A table already published (switched on in the dashboard) is skipped.
do $$
declare t text;
begin
  foreach t in array array['items', 'claims', 'conversations'] loop
    if not exists (
      select 1 from pg_publication_tables where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = t
    ) then
      execute format('alter publication supabase_realtime add table public.%I', t);
    end if;
  end loop;
end $$;
