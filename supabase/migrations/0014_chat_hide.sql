-- #20: swiping a chat hides it from that person's list only. Run after 0012_realtime.sql.
-- Each side's hide time sits on the chat, written only by hide_chat() and unhide_chat(). The app shows the chat
-- again when a message is newer than the time. The chat and its messages are kept.

-- no grant to the API roles: 0005 revoked update on conversations
alter table public.conversations add column finder_hidden_at timestamptz;
alter table public.conversations add column owner_hidden_at timestamptz;

-- Sets or clears the caller's own side. Used only by the two functions below.
create function public.set_chat_hidden(claim uuid, at timestamptz) returns void
language plpgsql security definer set search_path = '' as $$
begin
  update public.conversations c set
    finder_hidden_at = case when auth.uid() = c.finder_id then at else c.finder_hidden_at end,
    owner_hidden_at = case when auth.uid() = c.owner_id then at else c.owner_hidden_at end
  where c.claim_id = claim and auth.uid() in (c.finder_id, c.owner_id);
  if not found then
    raise exception 'only the finder and the owner of this chat' using errcode = '42501';
  end if;
end $$;

create function public.hide_chat(claim_id uuid) returns void
language sql security definer set search_path = '' as $$
  select public.set_chat_hidden(hide_chat.claim_id, now())
$$;

create function public.unhide_chat(claim_id uuid) returns void
language sql security definer set search_path = '' as $$
  select public.set_chat_hidden(unhide_chat.claim_id, null)
$$;

revoke execute on function public.set_chat_hidden(uuid, timestamptz), public.hide_chat(uuid), public.unhide_chat(uuid)
  from public, anon, authenticated;
grant execute on function public.hide_chat(uuid), public.unhide_chat(uuid) to authenticated;
