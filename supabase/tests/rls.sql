-- Checks for the migrations (0001_core.sql onwards). Run after prelude.sql and the migrations. Any failure stops psql.
\set ON_ERROR_STOP 1

-- Two students sign up
insert into auth.users (id, email, raw_user_meta_data) values
  ('11111111-1111-1111-1111-111111111111', 'ana@example.edu', '{"full_name":"Ana","consent":true}'),
  ('22222222-2222-2222-2222-222222222222', 'ben@example.edu', '{}');

do $$ begin
  assert (select count(*) from public.profiles) = 2, 'a profile per sign-up';
  assert (select consent_at is not null from public.profiles where full_name = 'Ana'), 'consent recorded';
  assert (select consent_at is null from public.profiles where id = '22222222-2222-2222-2222-222222222222'), 'no consent, no timestamp';
  assert (select count(*) from public.buildings) = 17, '17 buildings seeded';
  assert (select count(*) from public.categories) = 12, '12 categories seeded';
end $$;

-- Ana reports a found item
set role authenticated;
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
insert into public.items (report_type, item_name, category_id, building_id, floor)
values ('found', 'Vacuum tumbler, black', 'bottles', 'ceafa', 1);

-- (checked as the database owner: the API roles can't read reporter_id since 0003)
reset role;
do $$ begin
  assert (select reporter_id from public.items limit 1) = '11111111-1111-1111-1111-111111111111', 'reporter defaults to the signed-in user';
end $$;
set role authenticated;

-- Floor 9 does not exist in CEAFA (5 floors)
do $$ begin
  insert into public.items (report_type, item_name, category_id, building_id, floor) values ('lost', 'Keys', 'keys', 'ceafa', 9);
  raise exception 'floor check missing';
exception when check_violation then null;
end $$;

-- Ana cannot report as Ben
do $$ begin
  insert into public.items (reporter_id, report_type, item_name, category_id, building_id, floor)
  values ('22222222-2222-2222-2222-222222222222', 'lost', 'Keys', 'keys', 'cics', 1);
  raise exception 'impersonation allowed';
exception when insufficient_privilege then null;
end $$;

-- Ana cannot make herself staff
do $$ begin
  update public.profiles set role = 'admin' where id = auth.uid();
  raise exception 'role escalation allowed';
exception when insufficient_privilege then null;
end $$;

-- Ana cannot hand her report to someone else
do $$ begin
  update public.items set reporter_id = '22222222-2222-2222-2222-222222222222';
  raise exception 'reporter change allowed';
exception when insufficient_privilege then null;
end $$;

-- A resolved report exists (set up as the owner of the database)
reset role;
insert into public.items (reporter_id, report_type, item_name, category_id, building_id, floor, status)
values ('11111111-1111-1111-1111-111111111111', 'found', 'Old umbrella', 'accessories', 'cics', 1, 'resolved');

-- Visitors see only open reports and cannot write
set role anon;
select set_config('request.jwt.claim.sub', '', false);
do $$ begin
  assert (select count(*) from public.items) = 1, 'anon sees only open reports';
  assert (select count(*) from public.profiles) = 0, 'anon sees no profiles';
  assert (select count(*) from public.buildings) = 17, 'anon can read buildings';
end $$;
do $$ begin
  insert into public.items (report_type, item_name, category_id, building_id, floor) values ('lost', 'Bag', 'bags', 'gym', 1);
  raise exception 'anon insert allowed';
exception when insufficient_privilege or not_null_violation then null;
end $$;

-- Ben sees open reports and only his own profile, and cannot edit Ana's report
set role authenticated;
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$
declare changed int;
begin
  assert (select count(*) from public.items) = 1, 'Ben sees only open reports';
  assert (select count(*) from public.profiles) = 1, 'Ben sees only his profile';
  update public.items set item_name = 'Hacked' where true;
  get diagnostics changed = row_count;
  assert changed = 0, 'Ben edited Ana''s report';
end $$;

-- Ana still sees her resolved report
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
do $$ begin
  assert (select count(*) from public.items) = 2, 'reporter sees her resolved report';
end $$;

-- 0003: nobody reads reporter_id through the API; every other column still reads
set role anon;
select set_config('request.jwt.claim.sub', '', false);
do $$ begin
  perform reporter_id from public.items;
  raise exception 'anon can read reporter_id';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  assert (select item_name from public.items limit 1) = 'Vacuum tumbler, black', 'anon reads the other columns';
end $$;
set role authenticated;
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$ begin
  perform reporter_id from public.items;
  raise exception 'a signed-in user can read reporter_id';
exception when insufficient_privilege then null;
end $$;

-- 0003: Ben can't add photos to Ana's report, as rows or as files
do $$
declare tumbler text := (select id::text from public.items where item_name = 'Vacuum tumbler, black');
begin
  begin
    insert into public.item_photos (item_id, path, position) values (tumbler::uuid, tumbler || '/0.webp', 0);
    raise exception 'Ben added a photo row to Ana''s report';
  exception when insufficient_privilege then null;
  end;
  begin
    insert into storage.objects (bucket_id, name) values ('item-photos', tumbler || '/0.webp');
    raise exception 'Ben uploaded a photo to Ana''s report';
  exception when insufficient_privilege then null;
  end;
end $$;

-- 0003: Ana can, under her report's folder only
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
do $$
declare tumbler text := (select id::text from public.items where item_name = 'Vacuum tumbler, black');
begin
  insert into public.item_photos (item_id, path, position) values (tumbler::uuid, tumbler || '/0.webp', 0);
  insert into storage.objects (bucket_id, name) values ('item-photos', tumbler || '/0.webp');
  begin
    insert into storage.objects (bucket_id, name) values ('item-photos', 'not-a-report/0.webp');
    raise exception 'a file outside a report''s folder was allowed';
  exception when insufficient_privilege then null;
  end;
  begin
    insert into storage.objects (bucket_id, name) values ('item-photos', '0.webp');
    raise exception 'a file at the bucket root was allowed';
  exception when insufficient_privilege then null;
  end;
end $$;
set role anon;
do $$ begin
  assert (select count(*) from public.item_photos) = 1, 'anyone sees photos of an open report';
end $$;

-- 0004: Cara, a third student with nothing to do with the tumbler; Ana also has a lost report
reset role;
insert into auth.users (id, email) values ('33333333-3333-3333-3333-333333333333', 'cara@example.edu');
set role authenticated;
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
insert into public.items (report_type, item_name, category_id, building_id, floor) values ('lost', 'Blue notebook', 'books-notes', 'cics', 2);

-- 0004: nobody claims their own report
do $$ begin
  insert into public.claims (item_id, proof) select id, 'My initials are inside the lid' from public.items where item_name = 'Vacuum tumbler, black';
  raise exception 'Ana claimed her own report';
exception when insufficient_privilege then null;
end $$;

-- 0004: Ben claims the tumbler; it is held
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
insert into public.claims (item_id, proof) select id, 'A scratch shaped like a 7 under the base' from public.items where item_name = 'Vacuum tumbler, black';
do $$ begin
  assert (select status from public.items where item_name = 'Vacuum tumbler, black') = 'pending_claim', 'a claim holds the item';
  assert (select count(*) from public.notifications) = 0, 'the claimant is not told about his own claim';
end $$;
do $$ begin
  insert into public.claims (item_id, proof) select id, 'It is blue with my name inside' from public.items where item_name = 'Blue notebook';
  raise exception 'a lost report was claimed';
exception when insufficient_privilege then null;
end $$;
reset role;
select set_config('test.claim', (select id::text from public.claims limit 1), false);
set role authenticated;

-- 0004: Cara can't claim a held item, see Ben's claim, or put a photo in its folder
select set_config('request.jwt.claim.sub', '33333333-3333-3333-3333-333333333333', false);
do $$ begin
  insert into public.claims (item_id, proof) select id, 'It is mine, black and steel' from public.items where item_name = 'Vacuum tumbler, black';
  raise exception 'a second claim was allowed';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  assert (select count(*) from public.claims) = 0, 'Cara sees no claims';
end $$;
do $$ begin
  insert into storage.objects (bucket_id, name) values ('proofs', current_setting('test.claim') || '/9.webp');
  raise exception 'Cara uploaded into Ben''s claim';
exception when insufficient_privilege then null;
end $$;

-- 0004: Ben adds his proof photo once, under his claim's folder, and can't decide his own claim
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$
declare claim text := current_setting('test.claim');
begin
  insert into storage.objects (bucket_id, name) values ('proofs', claim || '/0.webp');
  update public.claims set proof_path = claim || '/0.webp';
  begin
    update public.claims set proof_path = claim || '/1.webp';
    raise exception 'the proof photo was replaced';
  exception when insufficient_privilege then null;
  end;
  begin
    update public.claims set status = 'approved';
    raise exception 'Ben approved his own claim';
  exception when insufficient_privilege then null;
  end;
end $$;

-- 0004: Cara can't see the proof photo; Ana, the finder, sees the claim and its photo, and rejects it with a reason
select set_config('request.jwt.claim.sub', '33333333-3333-3333-3333-333333333333', false);
do $$ begin
  assert (select count(*) from storage.objects where bucket_id = 'proofs') = 0, 'Cara sees no proof photos';
end $$;
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
do $$ begin
  assert (select count(*) from public.claims) = 1, 'Ana sees the claim on her report';
  assert (select count(*) from storage.objects where bucket_id = 'proofs') = 1, 'Ana sees its proof photo';
  assert (select count(*) from public.notifications where kind = 'claim_received') = 1, 'Ana was told about the claim';
  update public.claims set status = 'rejected', reject_reason = 'The dent is on the other side.';
  assert (select status from public.items where item_name = 'Vacuum tumbler, black') = 'active', 'a rejection reopens the item';
  assert (select decided_at is not null from public.claims), 'the decision is timed';
end $$;
do $$ begin
  update public.claims set status = 'approved';
  raise exception 'a decided claim changed';
exception when check_violation then null;
end $$;

-- 0004: Ben is told, marks it read, and can't rewrite or forge notifications
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$ begin
  assert (select kind from public.notifications) = 'claim_rejected', 'Ben was told about the rejection';
  update public.notifications set read_at = now();
  assert (select read_at is not null from public.notifications), 'Ben marked it read';
end $$;
do $$ begin
  update public.notifications set kind = 'claim_approved';
  raise exception 'a notification was rewritten';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  insert into public.notifications (user_id, kind, item_id)
  select '22222222-2222-2222-2222-222222222222', 'claim_approved', id from public.items limit 1;
  raise exception 'a notification was forged';
exception when insufficient_privilege then null;
end $$;

-- 0004: Ben tries again with a better detail; Ana approves; the item stays held for the handover
insert into public.claims (item_id, proof) select id, 'A cat sticker on the lid, half peeled off' from public.items where item_name = 'Vacuum tumbler, black';
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
do $$ begin
  update public.claims set status = 'approved' where status = 'pending';
  assert (select status from public.items where item_name = 'Vacuum tumbler, black') = 'pending_claim', 'an approval keeps the item held';
  assert (select count(*) from public.my_items()) = 3, 'My reports lists all of Ana''s, the resolved one too';
end $$;
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$ begin
  assert (select count(*) from public.notifications where kind = 'claim_approved') = 1, 'Ben was told about the approval';
  assert (select count(*) from public.my_items()) = 0, 'Ben has no reports';
end $$;

-- 0004: visitors see no claims at all
set role anon;
select set_config('request.jwt.claim.sub', '', false);
do $$ begin
  perform 1 from public.claims;
  raise exception 'anon can read claims';
exception when insufficient_privilege then null;
end $$;

-- 0005: the approval opened one private chat, for Ana and Ben; the rejected claim opened none
reset role;
do $$ begin
  assert (select count(*) from public.conversations) = 1, 'one chat, for the approved claim only';
  assert (select finder_id = '11111111-1111-1111-1111-111111111111' and owner_id = '22222222-2222-2222-2222-222222222222'
          from public.conversations), 'the finder and the owner are in it';
end $$;
select set_config('test.chat', (select claim_id::text from public.conversations), false);
set role authenticated;

-- 0005: Ben writes first; he can't write as Ana, edit a message or mark the item returned
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
insert into public.messages (conversation_id, body) values (current_setting('test.chat')::uuid, 'Hi, can we meet at the CICS lobby?');
do $$ begin
  assert (select count(*) from public.conversations) = 1, 'Ben sees his chat';
  assert (select sender_id from public.messages) = auth.uid(), 'the message is from Ben';
  update public.items set status = 'resolved' where item_name = 'Vacuum tumbler, black';
  assert (select status from public.items where item_name = 'Vacuum tumbler, black') = 'pending_claim', 'Ben can''t mark it returned';
end $$;
do $$ begin
  insert into public.messages (conversation_id, sender_id, body)
  values (current_setting('test.chat')::uuid, '11111111-1111-1111-1111-111111111111', 'Sure');
  raise exception 'Ben wrote as Ana';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  update public.messages set body = 'Never mind';
  raise exception 'a message was edited';
exception when insufficient_privilege then null;
end $$;

-- 0005: Cara sees neither the chat nor its messages, and can't write in it
select set_config('request.jwt.claim.sub', '33333333-3333-3333-3333-333333333333', false);
do $$ begin
  assert (select count(*) from public.conversations) = 0, 'Cara sees no chats';
  assert (select count(*) from public.messages) = 0, 'Cara sees no messages';
end $$;
do $$ begin
  insert into public.messages (conversation_id, body) values (current_setting('test.chat')::uuid, 'Is it really yours?');
  raise exception 'Cara wrote in a chat that is not hers';
exception when insufficient_privilege then null;
end $$;

-- 0005: Ana replies and marks the tumbler returned; Ben still sees the item he got back, Cara no longer does
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
insert into public.messages (conversation_id, body) values (current_setting('test.chat')::uuid, 'Sure, see you at 3 PM.');
do $$ begin
  assert (select count(*) from public.messages) = 2, 'Ana sees both messages';
end $$;
-- 0010: the finder can't close the handover alone, not even with a direct update
do $$ begin
  update public.items set status = 'resolved' where item_name = 'Vacuum tumbler, black';
  raise exception 'the finder resolved the report alone';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  assert not public.confirm_return(current_setting('test.chat')::uuid), 'one side is not enough';
end $$;
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$ begin
  assert public.confirm_return(current_setting('test.chat')::uuid), 'both sides close it';
  assert (select count(*) from public.items where item_name = 'Vacuum tumbler, black') = 1, 'Ben still sees the item he got back';
end $$;
select set_config('request.jwt.claim.sub', '33333333-3333-3333-3333-333333333333', false);
do $$ begin
  assert (select count(*) from public.items where item_name = 'Vacuum tumbler, black') = 0, 'a returned item leaves Browse';
end $$;

-- 0005: visitors see no chats
set role anon;
select set_config('request.jwt.claim.sub', '', false);
do $$ begin
  perform 1 from public.conversations;
  raise exception 'anon can read chats';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  perform 1 from public.messages;
  raise exception 'anon can read messages';
exception when insufficient_privilege then null;
end $$;

-- 0006: Ana puts up a profile photo in her own folder only; nobody else sees it
set role authenticated;
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
insert into storage.objects (bucket_id, name) values ('avatars', '11111111-1111-1111-1111-111111111111/avatar.webp');
do $$ begin
  assert (select count(*) from storage.objects where bucket_id = 'avatars') = 1, 'Ana sees her photo';
  insert into storage.objects (bucket_id, name) values ('avatars', '22222222-2222-2222-2222-222222222222/avatar.webp');
  raise exception 'Ana put a photo in Ben''s folder';
exception when insufficient_privilege then null;
end $$;
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
do $$ begin
  assert (select count(*) from storage.objects where bucket_id = 'avatars') = 0, 'Ben can''t see Ana''s photo';
  update storage.objects set name = '22222222-2222-2222-2222-222222222222/avatar.webp' where bucket_id = 'avatars';
end $$;
reset role;
do $$ begin
  assert (select name from storage.objects where bucket_id = 'avatars') = '11111111-1111-1111-1111-111111111111/avatar.webp',
    'Ben can''t move Ana''s photo';
end $$;

-- 0007: Dee works the security desk (made staff in the SQL editor)
insert into auth.users (id, email, raw_user_meta_data) values
  ('44444444-4444-4444-4444-444444444444', 'dee@example.edu', '{"full_name":"Dee","consent":true}');
update public.profiles set role = 'desk' where id = '44444444-4444-4444-4444-444444444444';

-- Dee logs a surrendered umbrella on shelf B-04
set role authenticated;
select set_config('request.jwt.claim.sub', '44444444-4444-4444-4444-444444444444', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor)
values ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'found', 'Sample item: blue umbrella', 'accessories', 'cics', 2);
insert into public.desk_items (item_id, shelf) values ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'B-04');
do $$ begin
  assert (select shelf from public.desk_items) = 'B-04', 'the desk reads its shelf';
  insert into public.desk_items (item_id, shelf, logged_by)
  values ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'B-05', '11111111-1111-1111-1111-111111111111');
  raise exception 'logged as someone else';
exception when insufficient_privilege then null;
end $$;
-- only found reports go on a shelf
insert into public.items (id, report_type, item_name, category_id, building_id, floor)
values ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'lost', 'Sample item: keys', 'keys', 'cics', 1);
do $$ begin
  insert into public.desk_items (item_id, shelf) values ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'B-05');
  raise exception 'a lost report went on a shelf';
exception when insufficient_privilege then null;
end $$;

-- A student never sees the shelf, can't log an item, and can't release one
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
do $$ begin
  assert (select count(*) from public.desk_items) = 0, 'a student reads the desk';
  insert into public.desk_items (item_id, shelf) values ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'C-01');
  raise exception 'a student logged an item';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  perform public.release_item('dddddddd-dddd-dddd-dddd-dddddddddddd');
  raise exception 'a student released an item';
exception when insufficient_privilege then null;
end $$;

-- Ben claims the umbrella; the desk can't release it before approving
select set_config('request.jwt.claim.sub', '22222222-2222-2222-2222-222222222222', false);
insert into public.claims (item_id, proof) values ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'Wooden handle with a crack near the tip');
select set_config('request.jwt.claim.sub', '44444444-4444-4444-4444-444444444444', false);
do $$ begin
  perform public.release_item('dddddddd-dddd-dddd-dddd-dddddddddddd');
  raise exception 'released without an approved claim';
exception when check_violation then null;
end $$;
update public.claims set status = 'approved' where item_id = 'dddddddd-dddd-dddd-dddd-dddddddddddd';
select public.release_item('dddddddd-dddd-dddd-dddd-dddddddddddd');
do $$ begin
  perform public.release_item('dddddddd-dddd-dddd-dddd-dddddddddddd');
  raise exception 'released twice';
exception when check_violation then null;
end $$;
reset role;
do $$ begin
  assert (select status from public.items where id = 'dddddddd-dddd-dddd-dddd-dddddddddddd') = 'resolved', 'release closes the report';
  assert (select released_by from public.desk_items) = '44444444-4444-4444-4444-444444444444', 'the release records who did it';
  assert (select d.claim_id = c.id from public.desk_items d join public.claims c on c.item_id = d.item_id and c.status = 'approved'),
    'the release records the claim';
end $$;

-- 0007: visitors see no desk
set role anon;
do $$ begin
  perform 1 from public.desk_items;
  raise exception 'anon can read the desk';
exception when insufficient_privilege then null;
end $$;

-- 0008: Eve claims Ana's calculator, then deletes her account (the delete-account function removes her auth user)
reset role;
insert into auth.users (id, email, raw_user_meta_data) values ('55555555-5555-5555-5555-555555555555', 'eve@example.edu', '{}');
set role authenticated;
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor)
values ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'found', 'Sample item: calculator', 'electronics', 'cics', 1);
select set_config('request.jwt.claim.sub', '55555555-5555-5555-5555-555555555555', false);
insert into public.claims (item_id, proof) values ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'My initials scratched on the back');
reset role;
do $$ begin
  assert (select status from public.items where id = 'cccccccc-cccc-cccc-cccc-cccccccccccc') = 'pending_claim', 'the claim holds the item';
end $$;
delete from auth.users where id = '55555555-5555-5555-5555-555555555555';
-- Ben deletes his too: the desk keeps its release record, without the claim
delete from auth.users where id = '22222222-2222-2222-2222-222222222222';
do $$ begin
  assert (select count(*) from public.profiles where id in ('55555555-5555-5555-5555-555555555555', '22222222-2222-2222-2222-222222222222')) = 0,
    'the profiles go';
  assert (select count(*) from public.claims where claimant_id in ('55555555-5555-5555-5555-555555555555', '22222222-2222-2222-2222-222222222222')) = 0,
    'their claims go';
  assert (select status from public.items where id = 'cccccccc-cccc-cccc-cccc-cccccccccccc') = 'active', 'the item opens to claims again';
  assert (select released_at is not null and claim_id is null from public.desk_items), 'the release time stays, the claim goes';
end $$;

-- 0010: a return closes only when both the finder (Fay) and the owner (Gil) confirm; Hana is a third student
reset role;
insert into auth.users (id, email) values
  ('66666666-6666-6666-6666-666666666666', 'fay@example.edu'),
  ('77777777-7777-7777-7777-777777777777', 'gil@example.edu'),
  ('88888888-8888-8888-8888-888888888888', 'hana@example.edu');
set role authenticated;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor) values
  ('f1f1f1f1-0000-0000-0000-000000000001', 'found', 'Sample item: wallet', 'accessories', 'cics', 1),
  ('f1f1f1f1-0000-0000-0000-000000000002', 'found', 'Sample item: charger', 'electronics', 'cics', 1),
  ('f1f1f1f1-0000-0000-0000-000000000003', 'found', 'Sample item: scarf', 'accessories', 'cics', 1);
select set_config('request.jwt.claim.sub', '88888888-8888-8888-8888-888888888888', false);
insert into public.claims (id, item_id, proof) values
  ('c1c1c1c1-0000-0000-0000-000000000009', 'f1f1f1f1-0000-0000-0000-000000000003', 'A loose thread at one end');
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
update public.claims set status = 'rejected' where id = 'c1c1c1c1-0000-0000-0000-000000000009';
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
insert into public.claims (id, item_id, proof) values
  ('c1c1c1c1-0000-0000-0000-000000000001', 'f1f1f1f1-0000-0000-0000-000000000001', 'A folded bus ticket inside'),
  ('c1c1c1c1-0000-0000-0000-000000000002', 'f1f1f1f1-0000-0000-0000-000000000002', 'Blue tape around the cable'),
  ('c1c1c1c1-0000-0000-0000-000000000003', 'f1f1f1f1-0000-0000-0000-000000000003', 'My initials sewn in a corner');
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
update public.claims set status = 'approved'
where id in ('c1c1c1c1-0000-0000-0000-000000000001', 'c1c1c1c1-0000-0000-0000-000000000002');

-- pending and rejected claims have nothing to confirm, for either person on them
do $$
declare
  who text;
  claim uuid;
begin
  for who, claim in values
    ('66666666-6666-6666-6666-666666666666', 'c1c1c1c1-0000-0000-0000-000000000003'::uuid),
    ('77777777-7777-7777-7777-777777777777', 'c1c1c1c1-0000-0000-0000-000000000003'),
    ('66666666-6666-6666-6666-666666666666', 'c1c1c1c1-0000-0000-0000-000000000009'),
    ('88888888-8888-8888-8888-888888888888', 'c1c1c1c1-0000-0000-0000-000000000009'),
    -- and a third student has no part in an approved one
    ('88888888-8888-8888-8888-888888888888', 'c1c1c1c1-0000-0000-0000-000000000001')
  loop
    perform set_config('request.jwt.claim.sub', who, false);
    begin
      perform public.confirm_return(claim);
      raise exception 'confirmed by % on %', who, claim;
    exception when insufficient_privilege then null;
    end;
    begin
      perform public.withdraw_return(claim);
      raise exception 'withdrawn by % on %', who, claim;
    exception when insufficient_privilege then null;
    end;
  end loop;
end $$;

-- students can't write the columns, and visitors can't call the functions
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
do $$ begin
  update public.conversations set owner_confirmed_at = now();
  raise exception 'a confirmation column was written directly';
exception when insufficient_privilege then null;
end $$;
set role anon;
do $$ begin
  perform public.confirm_return('c1c1c1c1-0000-0000-0000-000000000001');
  raise exception 'a visitor confirmed';
exception when insufficient_privilege then null;
end $$;

-- the finder confirms, twice: still open, one notification, to the owner
set role authenticated;
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000001'), 'one side is not enough';
end $$;
select set_config('test.at', (select finder_confirmed_at::text from public.conversations
                              where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001'), false);
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000001'), 'the same side twice is not enough';
  assert (select finder_confirmed_at::text = current_setting('test.at') and owner_confirmed_at is null
          from public.conversations where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001'), 'the second tap changes nothing';
end $$;
reset role;
do $$ begin
  assert (select status from public.items where id = 'f1f1f1f1-0000-0000-0000-000000000001') = 'pending_claim', 'still open';
  assert (select count(*) from public.notifications
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001' and kind = 'return_confirmed') = 1, 'one notification';
  assert (select user_id from public.notifications
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001' and kind = 'return_confirmed')
         = '77777777-7777-7777-7777-777777777777', 'to the owner';
end $$;

-- the finder withdraws, so the owner's confirmation alone does not close it; then the finder confirms again
set role authenticated;
select public.withdraw_return('c1c1c1c1-0000-0000-0000-000000000001');
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000001'), 'the withdrawn side does not count';
  assert (select status from public.items where id = 'f1f1f1f1-0000-0000-0000-000000000001') = 'pending_claim', 'still open';
end $$;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
do $$ begin
  assert public.confirm_return('c1c1c1c1-0000-0000-0000-000000000001'), 'owner then finder closes it';
end $$;

-- the other order: owner, then finder
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000002'), 'one side is not enough';
end $$;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
do $$ begin
  assert public.confirm_return('c1c1c1c1-0000-0000-0000-000000000002'), 'both sides close it';
end $$;

-- once returned, nothing can be withdrawn or confirmed again
do $$ begin
  perform public.withdraw_return('c1c1c1c1-0000-0000-0000-000000000001');
  raise exception 'withdrawn after the return';
exception when check_violation then null;
end $$;
do $$ begin
  perform public.confirm_return('c1c1c1c1-0000-0000-0000-000000000001');
  raise exception 'confirmed after the return';
exception when check_violation then null;
end $$;
reset role;
do $$ begin
  assert (select count(*) from public.items where status = 'resolved'
          and id in ('f1f1f1f1-0000-0000-0000-000000000001', 'f1f1f1f1-0000-0000-0000-000000000002')) = 2, 'both resolved';
  assert (select count(*) from public.notifications n join public.conversations c using (claim_id)
          where c.finder_id = '66666666-6666-6666-6666-666666666666' and n.kind = 'returned') = 4, 'two returns, two each';
  assert (select count(distinct (claim_id, user_id)) from public.notifications
          where kind = 'returned' and claim_id in ('c1c1c1c1-0000-0000-0000-000000000001', 'c1c1c1c1-0000-0000-0000-000000000002')) = 4,
    'one returned per side per return';
end $$;

-- 0011: Gil ticks lost reports while confirming; they close only when the return resolves, and only Gil's own
set role authenticated;
select set_config('request.jwt.claim.sub', '88888888-8888-8888-8888-888888888888', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor) values
  ('a1a1a1a1-0000-0000-0000-000000000009', 'lost', 'Sample item: Hana lost cap', 'accessories', 'cics', 1);
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor) values
  ('a1a1a1a1-0000-0000-0000-000000000001', 'lost', 'Sample item: lost one', 'accessories', 'cics', 1),
  ('a1a1a1a1-0000-0000-0000-000000000002', 'lost', 'Sample item: lost two', 'accessories', 'cics', 1),
  ('a1a1a1a1-0000-0000-0000-000000000003', 'lost', 'Sample item: lost three', 'accessories', 'cics', 1),
  ('a1a1a1a1-0000-0000-0000-000000000004', 'lost', 'Sample item: lost four', 'accessories', 'cics', 1),
  ('a1a1a1a1-0000-0000-0000-000000000005', 'found', 'Sample item: Gil found pen', 'accessories', 'cics', 1);
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor) values
  ('f1f1f1f1-0000-0000-0000-000000000004', 'found', 'Sample item: mug', 'bottles', 'cics', 1),
  ('f1f1f1f1-0000-0000-0000-000000000005', 'found', 'Sample item: notebook', 'accessories', 'cics', 1);
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
insert into public.claims (id, item_id, proof) values
  ('c1c1c1c1-0000-0000-0000-000000000004', 'f1f1f1f1-0000-0000-0000-000000000004', 'A chip on the handle'),
  ('c1c1c1c1-0000-0000-0000-000000000005', 'f1f1f1f1-0000-0000-0000-000000000005', 'A map drawn on page one');
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
update public.claims set status = 'approved'
where id in ('c1c1c1c1-0000-0000-0000-000000000004', 'c1c1c1c1-0000-0000-0000-000000000005');

-- Gil confirms first, ticking lost one, Hana's report and Gil's own found report
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000004', array[
    'a1a1a1a1-0000-0000-0000-000000000001', 'a1a1a1a1-0000-0000-0000-000000000009',
    'a1a1a1a1-0000-0000-0000-000000000005']::uuid[]), 'one side is not enough';
end $$;
-- nobody reads or writes the ticked list directly, so Fay never learns what Gil ticked
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
do $$ begin
  perform 1 from public.return_closes;
  raise exception 'a student read the ticked reports';
exception when insufficient_privilege then null;
end $$;
do $$ begin
  insert into public.return_closes values ('c1c1c1c1-0000-0000-0000-000000000004', 'a1a1a1a1-0000-0000-0000-000000000009');
  raise exception 'a student wrote a ticked report';
exception when insufficient_privilege then null;
end $$;
reset role;
do $$ begin
  assert (select count(*) from public.items where id::text like 'a1a1a1a1-%' and status = 'active') = 6,
    'nothing closes before both confirm';
end $$;

-- Gil takes it back and ticks lost two instead; tapping again with lost three changes nothing
set role authenticated;
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
select public.withdraw_return('c1c1c1c1-0000-0000-0000-000000000004');
select public.confirm_return('c1c1c1c1-0000-0000-0000-000000000004', array['a1a1a1a1-0000-0000-0000-000000000002']::uuid[]);
select public.confirm_return('c1c1c1c1-0000-0000-0000-000000000004', array['a1a1a1a1-0000-0000-0000-000000000003']::uuid[]);
-- Fay's undo does not drop Gil's ticks
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
select public.withdraw_return('c1c1c1c1-0000-0000-0000-000000000004');
do $$ begin
  assert public.confirm_return('c1c1c1c1-0000-0000-0000-000000000004'), 'both sides close it';
end $$;
reset role;
do $$ begin
  assert (select status from public.items where id = 'a1a1a1a1-0000-0000-0000-000000000002') = 'resolved', 'the ticked report closes';
  assert (select count(*) from public.items where status = 'active' and id in (
    'a1a1a1a1-0000-0000-0000-000000000001', 'a1a1a1a1-0000-0000-0000-000000000003', 'a1a1a1a1-0000-0000-0000-000000000009',
    'a1a1a1a1-0000-0000-0000-000000000005')) = 4,
    'a withdrawn tick, a late tick, another student''s report and a found report stay open';
end $$;

-- the other order: Fay first (trying to tick Gil's report), then Gil closes the return and ticks at once
set role authenticated;
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000005', array['a1a1a1a1-0000-0000-0000-000000000003']::uuid[]),
    'one side is not enough';
end $$;
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
do $$ begin
  assert public.confirm_return('c1c1c1c1-0000-0000-0000-000000000005', array[
    'a1a1a1a1-0000-0000-0000-000000000004', 'a1a1a1a1-0000-0000-0000-000000000009']::uuid[]), 'both sides close it';
end $$;
reset role;
do $$ begin
  assert (select status from public.items where id = 'a1a1a1a1-0000-0000-0000-000000000004') = 'resolved', 'the ticked report closes';
  assert (select status from public.items where id = 'a1a1a1a1-0000-0000-0000-000000000003') = 'active', 'Fay can''t tick Gil''s report';
  assert (select status from public.items where id = 'a1a1a1a1-0000-0000-0000-000000000009') = 'active', 'nor Gil Hana''s';
end $$;

-- 0013: "Confirm it too" does not outlive an undo or the completed return, and nothing else is removed
set role authenticated;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
insert into public.items (id, report_type, item_name, category_id, building_id, floor) values
  ('f1f1f1f1-0000-0000-0000-000000000006', 'found', 'Sample item: scarf', 'accessories', 'cics', 1),
  ('f1f1f1f1-0000-0000-0000-000000000007', 'found', 'Sample item: ruler', 'accessories', 'cics', 1);
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
insert into public.claims (id, item_id, proof) values
  ('c1c1c1c1-0000-0000-0000-000000000006', 'f1f1f1f1-0000-0000-0000-000000000006', 'A stitched letter G'),
  ('c1c1c1c1-0000-0000-0000-000000000007', 'f1f1f1f1-0000-0000-0000-000000000007', 'A scratch at 12 cm');
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
update public.claims set status = 'approved'
where id in ('c1c1c1c1-0000-0000-0000-000000000006', 'c1c1c1c1-0000-0000-0000-000000000007');
do $$ begin
  perform public.confirm_return('c1c1c1c1-0000-0000-0000-000000000006');
  perform public.confirm_return('c1c1c1c1-0000-0000-0000-000000000007');
end $$;
-- Gil, who has not confirmed, "undoes": the finder's confirmation and its notification stay
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
select public.withdraw_return('c1c1c1c1-0000-0000-0000-000000000007');
reset role;
do $$ begin
  assert (select count(*) from public.notifications where kind = 'return_confirmed'
          and claim_id in ('c1c1c1c1-0000-0000-0000-000000000006', 'c1c1c1c1-0000-0000-0000-000000000007')) = 2,
    'only the sender takes their notification back';
end $$;
create temp table kept as select id from public.notifications
  where not (claim_id is not distinct from 'c1c1c1c1-0000-0000-0000-000000000006' and kind = 'return_confirmed');

set role authenticated;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
select public.withdraw_return('c1c1c1c1-0000-0000-0000-000000000006');
reset role;
do $$ begin
  assert not exists (select 1 from public.notifications
                     where claim_id = 'c1c1c1c1-0000-0000-0000-000000000006' and kind = 'return_confirmed'),
    'undo removes the notification';
  assert (select count(*) from public.notifications) = (select count(*) from kept)
     and (select count(*) from public.notifications n join kept using (id)) = (select count(*) from kept),
    'undo touches nothing else';
end $$;

set role authenticated;
do $$ begin
  assert not public.confirm_return('c1c1c1c1-0000-0000-0000-000000000006'), 'one side is not enough';
end $$;
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
do $$ begin
  assert public.confirm_return('c1c1c1c1-0000-0000-0000-000000000006'), 'both sides close it';
end $$;
reset role;
do $$ begin
  assert not exists (select 1 from public.notifications
                     where claim_id = 'c1c1c1c1-0000-0000-0000-000000000006' and kind = 'return_confirmed'),
    'completion removes the notification';
  assert (select count(*) from public.notifications n join kept using (id)) = (select count(*) from kept),
    'completion keeps everyone else''s';
  assert (select count(*) from public.notifications
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000006' and kind = 'returned') = 2, 'both hear it is returned';
end $$;
drop table kept;

-- 0014: hiding a chat is per side: Fay (finder) and Gil (owner) set only their own time; Hana is a third student
set role authenticated;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
select public.hide_chat('c1c1c1c1-0000-0000-0000-000000000001');
do $$ begin
  assert (select finder_hidden_at is not null and owner_hidden_at is null from public.conversations
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001'), 'only the finder''s side is hidden';
end $$;
select set_config('request.jwt.claim.sub', '77777777-7777-7777-7777-777777777777', false);
select public.hide_chat('c1c1c1c1-0000-0000-0000-000000000001');
do $$ begin
  assert (select finder_hidden_at is not null and owner_hidden_at is not null from public.conversations
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001'), 'the owner sets their own side';
end $$;
select public.unhide_chat('c1c1c1c1-0000-0000-0000-000000000001');
do $$ begin
  assert (select finder_hidden_at is not null and owner_hidden_at is null from public.conversations
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001'), 'the owner''s undo leaves the finder''s side alone';
  begin
    update public.conversations set owner_hidden_at = now();
    raise exception 'a hide column was written directly';
  exception when insufficient_privilege then null;
  end;
  begin
    perform public.set_chat_hidden('c1c1c1c1-0000-0000-0000-000000000001', now());
    raise exception 'the helper was called directly';
  exception when insufficient_privilege then null;
  end;
end $$;
select set_config('request.jwt.claim.sub', '88888888-8888-8888-8888-888888888888', false);
do $$ begin
  begin
    perform public.hide_chat('c1c1c1c1-0000-0000-0000-000000000001');
    raise exception 'a third student hid the chat';
  exception when insufficient_privilege then null;
  end;
  begin
    perform public.unhide_chat('c1c1c1c1-0000-0000-0000-000000000001');
    raise exception 'a third student unhid the chat';
  exception when insufficient_privilege then null;
  end;
end $$;
set role anon;
do $$ begin
  perform public.hide_chat('c1c1c1c1-0000-0000-0000-000000000001');
  raise exception 'a visitor hid a chat';
exception when insufficient_privilege then null;
end $$;
set role authenticated;
select set_config('request.jwt.claim.sub', '66666666-6666-6666-6666-666666666666', false);
select public.unhide_chat('c1c1c1c1-0000-0000-0000-000000000001');
reset role;
do $$ begin
  assert (select finder_hidden_at is null and owner_hidden_at is null from public.conversations
          where claim_id = 'c1c1c1c1-0000-0000-0000-000000000001'), 'the finder''s undo clears their own time';
end $$;

reset role;
\echo 'RLS checks passed'

-- 0012: the tables the app listens to are published to Realtime, and reports never are
do $$ begin
  assert (select count(*) from pg_publication_tables
          where pubname = 'supabase_realtime' and tablename in ('claims', 'conversations')) = 2,
    'claims and conversations reach Realtime';
  assert not exists (select 1 from pg_publication_tables
                     where pubname = 'supabase_realtime' and tablename = 'items'),
    'items stay off Realtime, which could send reporter_id';
end $$;
