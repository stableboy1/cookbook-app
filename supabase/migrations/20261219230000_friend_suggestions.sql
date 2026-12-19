-- "People you may know": friends of your friends you have no friendship or request with yet,
-- most shared friends first. Security definer because you can't read other people's friendships;
-- it returns only ids and a count, and only for the signed-in user.
create function public.friend_suggestions()
returns table (id uuid, mutual int)
language sql stable security definer set search_path = public as $$
  with mine as (
    select case when requester = auth.uid() then addressee else requester end as friend
    from public.friendships
    where status = 'accepted' and auth.uid() in (requester, addressee)
  ), known as (
    select case when requester = auth.uid() then addressee else requester end as other
    from public.friendships
    where auth.uid() in (requester, addressee)
  ), theirs as (
    select case when f.requester = m.friend then f.addressee else f.requester end as person
    from public.friendships f
    join mine m on m.friend in (f.requester, f.addressee)
    where f.status = 'accepted'
  )
  select person, count(*)::int
  from theirs
  where auth.uid() is not null
    and person <> auth.uid()
    and person not in (select other from known)
  group by person
  order by count(*) desc
  limit 30;
$$;
revoke all on function public.friend_suggestions() from public, anon;
grant execute on function public.friend_suggestions() to authenticated;
