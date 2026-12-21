-- Profile pages: a short "about me" line, and a friend's friend list.
-- Only additions: older app versions keep working (they don't read or write bio).

alter table public.profiles add column if not exists bio text not null default '';
alter table public.profiles add constraint bio_length check (char_length(bio) <= 160);

-- The friends of [person], for their profile page. You only see this for yourself and
-- your friends (you can't read other people's friendships directly). Returns ids only;
-- the app reads the profiles like any other.
create function public.friends_of(person uuid)
returns table (id uuid)
language sql stable security definer set search_path = public as $$
  select case when f.requester = person then f.addressee else f.requester end
  from public.friendships f
  where f.status = 'accepted'
    and person in (f.requester, f.addressee)
    and auth.uid() is not null
    and (person = auth.uid() or public.are_friends(auth.uid(), person))
  limit 500;
$$;
revoke all on function public.friends_of(uuid) from public, anon;
grant execute on function public.friends_of(uuid) to authenticated;
