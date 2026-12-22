-- What people may and may not do on the server. Run by supabase/tests/run.sh; stops at the first
-- rule that doesn't hold. ana and ben are friends, eve is a stranger with an account, "" is signed out.
\set ON_ERROR_STOP 1
\set QUIET 1
\pset tuples_only on
\pset format unaligned

create schema test;
create table test.people (name text primary key, id uuid not null);
insert into test.people values
  ('ana', '00000000-0000-0000-0000-00000000000a'),
  ('ben', '00000000-0000-0000-0000-00000000000b'),
  ('eve', '00000000-0000-0000-0000-00000000000e'),
  ('admin', '00000000-0000-0000-0000-0000000000ad');
grant usage on schema test to anon, authenticated;
grant select on test.people to anon, authenticated;

create function test.id(who text) returns uuid language sql stable as
  $$ select id from test.people where name = who $$;

-- Become someone ('' = signed out).
create procedure test.be(who text) language plpgsql as $$
begin
  perform set_config('request.uid', coalesce(test.id(who)::text, ''), false);
  perform set_config('role', case when who = '' then 'anon' else 'authenticated' end, false);
end $$;

-- The statement must be refused.
create procedure test.refused(what text, statement text) language plpgsql as $$
begin
  begin
    execute statement;
  exception when others then
    raise notice 'ok  refused: % (%)', what, left(sqlerrm, 60);
    return;
  end;
  raise exception 'NOT REFUSED: %', what;
end $$;

-- The query must give this number.
create procedure test.gives(what text, query text, expected bigint) language plpgsql as $$
declare got bigint;
begin
  execute query into got;
  if got is distinct from expected then raise exception 'WRONG: % (expected %, got %)', what, expected, got; end if;
  raise notice 'ok  %', what;
end $$;

insert into auth.users select id, name || '@example.com' from test.people;
insert into public.profiles (id, username) select id, name from test.people where name <> 'eve';
insert into public.profiles (id, username, share_recipes) values (test.id('eve'), 'eve', true);
insert into public.friendships values (test.id('ana'), test.id('ben'), 'accepted');
insert into public.app_admins values (test.id('admin'));
delete from public.notifications;

-- ---- Sharing between friends works ----
call test.be('ana');
insert into storage.objects (bucket_id, name) values ('post-photos', test.id('ana') || '/private.jpg');
insert into storage.objects (bucket_id, name) values ('post-photos', test.id('ana') || '/chat.jpg');
insert into public.posts (author, title) values (test.id('ana'), 'Soup');
insert into public.messages (recipient, body, photo_path) values (test.id('ben'), 'hi', test.id('ana') || '/chat.jpg');
insert into public.shared_recipes (local_id, title, updated_at) values (1, 'Soup', 1);
call test.be('ben');
call test.gives('a friend sees the post', 'select count(*) from public.posts', 1);
call test.gives('a friend gets the message', 'select count(*) from public.messages', 1);
call test.gives('a friend sees the photo in the chat, not the private one', 'select count(*) from storage.objects', 1);
call test.gives('recipes stay hidden while sharing is off', 'select count(*) from public.shared_recipes', 0);
call test.be('ana');
update public.profiles set share_recipes = true where id = auth.uid();
call test.be('ben');
call test.gives('a friend sees shared recipes', 'select count(*) from public.shared_recipes', 1);

-- ---- Strangers and signed-out visitors see nothing ----
call test.be('eve');
call test.gives('a stranger sees no posts', 'select count(*) from public.posts', 0);
call test.gives('a stranger sees no messages', 'select count(*) from public.messages', 0);
call test.gives('a stranger sees no shared recipes', 'select count(*) from public.shared_recipes', 0);
call test.gives('a stranger sees no photos', 'select count(*) from storage.objects', 0);
call test.gives('a stranger sees no friendships', 'select count(*) from public.friendships', 0);
call test.refused('a stranger writes a message', $$insert into public.messages (recipient, body) values (test.id('ana'), 'x')$$);
call test.refused('a stranger makes themselves a friend', $$insert into public.friendships values (test.id('eve'), test.id('ana'), 'accepted')$$);
call test.refused('writing as someone else', $$insert into public.posts (author, title) values (test.id('ana'), 'x')$$);
call test.refused('making a notification', $$insert into public.notifications (recipient, actor, kind) values (test.id('ana'), test.id('eve'), 'like')$$);
call test.refused('making yourself admin', $$insert into public.app_admins values (test.id('eve'))$$);
call test.refused('reading push devices', $$select count(*) from public.push_devices$$);
call test.refused('reading the friend request log', $$select count(*) from public.friend_request_log$$);
call test.gives('a stranger reads no reports', 'select count(*) from public.problem_reports', 0);
call test.be('');
call test.refused('signed out: profiles', 'select count(*) from public.profiles');
call test.refused('signed out: posts', 'select count(*) from public.posts');
call test.refused('signed out: messages', 'select count(*) from public.messages');
call test.refused('signed out: reports', 'select count(*) from public.problem_reports');
call test.refused('signed out: delete account', 'select public.delete_my_account()');

-- ---- Someone else's private photo can't be sent along ----
call test.be('ben');
call test.refused('another person''s photo in a chat',
  $$insert into public.messages (recipient, body, photo_path) values (test.id('ana'), 'x', test.id('ana') || '/private.jpg')$$);
call test.refused('another person''s photo in a post',
  $$insert into public.posts (author, title, photo_path) values (test.id('ben'), 'x', test.id('ana') || '/private.jpg')$$);

-- ---- Every chat message notifies; the list keeps one unread line per sender ----
reset role;
create table test.sent (id uuid);
create function test.count_sent() returns trigger language plpgsql security definer as
  $$ begin insert into test.sent values (new.id); return new; end $$;
create trigger count_sent after insert on public.notifications for each row execute function test.count_sent();
call test.be('ana');
insert into public.messages (recipient, body) values (test.id('ben'), 'two');
insert into public.messages (recipient, body) values (test.id('ben'), 'three');
reset role;
call test.gives('both messages gave a notification', 'select count(*) from test.sent', 2);
call test.gives('one unread line in the list',
  $$select count(*) from public.notifications where recipient = test.id('ben') and kind = 'message'$$, 1);

-- ---- Limits ----
call test.be('eve');
do $$ begin
  for i in 1..3 loop
    insert into public.friendships (requester, addressee) values (test.id('eve'), test.id('ana'));
    delete from public.friendships where requester = test.id('eve');
  end loop;
end $$;
call test.refused('a fourth request to the same person today',
  $$insert into public.friendships (requester, addressee) values (test.id('eve'), test.id('ana'))$$);
insert into public.friendships (requester, addressee) values (test.id('eve'), test.id('ben'));
call test.refused('a huge showcase', $$update public.profiles set showcase = array[repeat('x', 5000)] where id = auth.uid()$$);

call test.be('');
insert into public.problem_reports (message) select 'spam' from generate_series(1, 10);
call test.refused('an 11th report in an hour, signed out', $$insert into public.problem_reports (message) values ('x')$$);
do $$ begin
  for i in 1..10 loop
    insert into storage.objects (bucket_id, name) values ('problem-reports', gen_random_uuid() || '.jpg');
  end loop;
end $$;
call test.refused('an 11th screenshot in an hour, signed out',
  $$insert into storage.objects (bucket_id, name) values ('problem-reports', gen_random_uuid() || '.jpg')$$);
call test.be('ben');
call test.refused('a screenshot with an odd name', $$insert into storage.objects (bucket_id, name) values ('problem-reports', 'x/y.html')$$);
insert into storage.objects (bucket_id, name) values ('problem-reports', '00000000-0000-0000-0000-000000000001.jpg');
insert into public.problem_reports (message, screenshot_path) values ('a friend can still report', '00000000-0000-0000-0000-000000000001.jpg');
call test.be('admin');
call test.gives('the admin reads all reports', 'select count(*) from public.problem_reports', 11);

-- ---- Delete account leaves nothing on the server ----
call test.be('ben');
select public.vote_aisle('halloumi', 'DAIRY');
call test.gives('your own screenshots are listed', 'select count(*) from public.my_report_screenshots()', 1);
delete from storage.objects where bucket_id = 'problem-reports';
select public.delete_my_account();
reset role;
call test.gives('profile gone', $$select count(*) from public.profiles where username = 'ben'$$, 0);
call test.gives('messages gone', 'select count(*) from public.messages', 0);
call test.gives('reports gone', $$select count(*) from public.problem_reports where message like 'a friend%'$$, 0);
call test.gives('aisle votes gone', 'select count(*) from public.aisle_votes', 0);
call test.gives('only your own screenshot was removed', $$select count(*) from storage.objects where bucket_id = 'problem-reports'$$, 10);
call test.gives('other people keep their account', 'select count(*) from public.profiles', 3);
