-- Safety beta (Dec 22): closes a photo gap, adds limits against flooding, notifies every chat
-- message and makes "Delete account" complete. Nothing is removed; older apps keep working.

-- 1. Chat photos must be your own upload, like photos in posts and comments. Before, someone who
--    knew the exact path of another person's private photo could send it to a friend and then see it.
drop policy "you write to friends as yourself" on public.messages;
create policy "you write to friends as yourself"
  on public.messages for insert to authenticated
  with check (
    sender = auth.uid()
    and public.are_friends(sender, recipient)
    and public.own_photo(photo_path)
  );

-- 2. Every chat message gives a notification. Before, a second message gave none while the first
--    was still unread. The list still shows one line per sender: the newest replaces the unread one.
create or replace function public.on_message() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  delete from public.notifications
    where recipient = new.recipient and actor = new.sender and kind = 'message' and read_at is null;
  perform public.notify(new.recipient, new.sender, 'message');
  return new;
end;
$$;

-- 3. Problem reports: at most 10 an hour per account. Reports without an account share their own
--    limit, so flooding those never stops a signed-in friend. "rate limit" is what the app looks for.
create function public.limit_problem_reports() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if (
    select count(*) from public.problem_reports
    where reporter is not distinct from auth.uid() and created_at > now() - interval '1 hour'
  ) >= 10 or (
    auth.uid() is null
    and (select count(*) from public.problem_reports where reporter is null and created_at > now() - interval '1 day') >= 40
  ) then
    raise exception 'rate limit: too many reports';
  end if;
  return new;
end;
$$;
revoke all on function public.limit_problem_reports() from public, anon, authenticated;
create trigger problem_report_limit before insert on public.problem_reports
  for each row execute function public.limit_problem_reports();

-- Screenshots: the same idea, plus a ceiling on what stays stored without an account (100 files).
create function public.may_add_report_screenshot() returns boolean
  language sql stable security definer set search_path = public as $$
  select count(*) filter (where created_at > now() - interval '1 hour') < 10
     and (auth.uid() is not null or count(*) < 100)
  from storage.objects
  where bucket_id = 'problem-reports' and owner_id is not distinct from auth.uid()::text;
$$;
revoke all on function public.may_add_report_screenshot() from public;
grant execute on function public.may_add_report_screenshot() to anon, authenticated;

drop policy "anyone adds a report screenshot" on storage.objects;
create policy "anyone adds a report screenshot"
  on storage.objects for insert to anon, authenticated
  with check (
    bucket_id = 'problem-reports'
    and name ~ '^[0-9a-f-]{36}\.jpg$'
    and public.may_add_report_screenshot()
  );

-- 4. Friend requests: at most 30 a day, and 3 a day to the same person (also after cancelling).
create table public.friend_request_log (
  requester uuid not null references public.profiles (id) on delete cascade,
  addressee uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now()
);
create index friend_request_log_requester on public.friend_request_log (requester, created_at);
-- No policies or grants: only the function below uses it.
alter table public.friend_request_log enable row level security;

create function public.limit_friend_requests() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then return new; end if;  -- the server itself (test accounts)
  delete from public.friend_request_log
    where requester = new.requester and created_at < now() - interval '1 day';
  if (select count(*) from public.friend_request_log where requester = new.requester) >= 30
    or (select count(*) from public.friend_request_log
        where requester = new.requester and addressee = new.addressee) >= 3 then
    raise exception 'rate limit: too many friend requests';
  end if;
  return new;
end;
$$;
revoke all on function public.limit_friend_requests() from public, anon, authenticated;
create trigger friend_request_limit before insert on public.friendships
  for each row execute function public.limit_friend_requests();

-- Counted after the row is really in (a refused or double request doesn't count).
create function public.log_friend_request() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is not null then
    insert into public.friend_request_log (requester, addressee) values (new.requester, new.addressee);
  end if;
  return new;
end;
$$;
revoke all on function public.log_friend_request() from public, anon, authenticated;
create trigger friend_request_logged after insert on public.friendships
  for each row execute function public.log_friend_request();

-- 5. Sensible sizes for fields that had none ("not valid": existing rows aren't checked).
alter table public.profiles add constraint showcase_length
  check (octet_length(array_to_string(showcase, ',')) <= 400) not valid;
alter table public.profiles add constraint showcase_recipes_length
  check (octet_length(showcase_recipes::text) <= 4000) not valid;
alter table public.messages add constraint message_photo_length
  check (char_length(photo_path) <= 200) not valid;

-- 6. Delete account: also your problem reports and shopping aisle votes. Files can only be removed
--    by the app (through Storage), so it first asks which report screenshots are yours.
create function public.my_report_screenshots() returns table (path text)
  language sql stable security definer set search_path = public as $$
  select screenshot_path from public.problem_reports
  where reporter = auth.uid() and screenshot_path is not null;
$$;
revoke all on function public.my_report_screenshots() from public, anon;
grant execute on function public.my_report_screenshots() to authenticated;

-- Uploaded by you: owner_id is set by Storage, so naming someone else's file in a report gives nothing.
create policy "you see your own report screenshots"
  on storage.objects for select to authenticated
  using (bucket_id = 'problem-reports' and owner_id = auth.uid()::text);
create policy "you remove your own report screenshots"
  on storage.objects for delete to authenticated
  using (bucket_id = 'problem-reports' and owner_id = auth.uid()::text);

create or replace function public.delete_my_account() returns void
  language sql security definer set search_path = public, auth as $$
  delete from public.problem_reports where reporter = auth.uid();
  delete from public.aisle_votes where voter = md5(auth.uid()::text || ':' || name);
  delete from auth.users where id = auth.uid();
$$;
