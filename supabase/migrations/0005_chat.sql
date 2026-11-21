-- A5: a private chat for each approved claim, so the finder and the owner can plan the handover.
-- Run after 0004_claims.sql.
-- A conversation opens when a claim is approved and is keyed by that claim: one claim, one chat. Only its two
-- people read or write it, and neither learns the other's name or contact details (profiles stay read-own).

create table public.conversations (
  claim_id uuid primary key references public.claims (id) on delete cascade,
  item_id uuid not null references public.items (id) on delete cascade,
  finder_id uuid not null references public.profiles (id) on delete cascade,
  owner_id uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now()
);
create index conversations_finder_idx on public.conversations (finder_id);
create index conversations_owner_idx on public.conversations (owner_id);
create index conversations_item_idx on public.conversations (item_id);

create table public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations (claim_id) on delete cascade,
  sender_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  body text not null check (char_length(btrim(body)) between 1 and 2000),
  created_at timestamptz not null default now()
);
create index messages_conversation_idx on public.messages (conversation_id, created_at);

-- Is the signed-in person the finder or the owner in this chat?
create function public.in_conversation(conv uuid) returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.conversations c where c.claim_id = conv and auth.uid() in (c.finder_id, c.owner_id))
$$;
revoke execute on function public.in_conversation(uuid) from public, anon;
grant execute on function public.in_conversation(uuid) to authenticated;

-- The approval opens the chat. A trigger of its own, so 0004 stays as it was applied.
create function public.open_conversation() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.conversations (claim_id, item_id, finder_id, owner_id)
  select new.id, new.item_id, i.reporter_id, new.claimant_id from public.items i where i.id = new.item_id;
  return null;
end $$;

create trigger claims_open_chat after update of status on public.claims
for each row when (old.status = 'pending' and new.status = 'approved') execute function public.open_conversation();

-- Row-level security
alter table public.conversations enable row level security;
alter table public.messages enable row level security;

create policy "conversations: the finder and the owner read" on public.conversations for select to authenticated
  using (auth.uid() in (finder_id, owner_id));
-- opened only by the trigger above
revoke all on public.conversations from anon;
revoke insert, update, delete on public.conversations from authenticated;

create policy "messages: the finder and the owner read" on public.messages for select to authenticated
  using (public.in_conversation(conversation_id));
create policy "messages: the finder and the owner write as themselves" on public.messages for insert to authenticated
  with check (sender_id = auth.uid() and public.in_conversation(conversation_id));
-- a message is sent once: no edits, no deletes, and the id, sender and time are the database's
revoke all on public.messages from anon;
revoke insert, update, delete on public.messages from authenticated;
grant insert (conversation_id, body) on public.messages to authenticated;

-- The owner keeps seeing the item they got back: a returned (resolved) report is otherwise readable only by its
-- reporter and desk staff. The finder marks it returned through the existing reporter update policy (0001).
create policy "items: the owner in a handover chat reads it" on public.items for select to authenticated
  using (exists (select 1 from public.conversations c where c.item_id = items.id and c.owner_id = auth.uid()));

-- New messages reach the other phone as they are sent (Realtime respects the policies above)
alter publication supabase_realtime add table public.messages;
