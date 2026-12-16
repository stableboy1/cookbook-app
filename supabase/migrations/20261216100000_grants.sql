-- New Supabase projects don't give the app's roles access to new tables automatically.
-- Grant exactly what the app uses; row level security still decides which rows.
grant usage on schema public to anon, authenticated;
grant select, insert, update on public.profiles to authenticated;
grant select, insert, update, delete on public.friendships to authenticated;
grant execute on function public.are_friends(uuid, uuid) to authenticated;

-- Before signing up you aren't signed in yet, so profiles can't be read. This only answers
-- "is this username free?" without showing anything else.
create function public.username_available(name text) returns boolean
  language sql stable security definer set search_path = public as $$
  select not exists (select 1 from public.profiles where username = lower(name));
$$;
revoke all on function public.username_available(text) from public;
grant execute on function public.username_available(text) to anon, authenticated;
