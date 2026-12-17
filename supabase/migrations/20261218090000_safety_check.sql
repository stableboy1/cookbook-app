-- Safety check before friends join (Dec 2026). Tightens rules; the app needs no change.

-- 1. Accepting a friend request may only change its status. Before, the person accepting
--    could also change who sent it, and so make themselves friends with anyone.
revoke update on public.friendships from authenticated;
grant update (status) on public.friendships to authenticated;

-- 2. Profiles: only these fields can be edited, and a profile picture is either your own
--    upload or your Google picture (no links to other websites).
revoke update on public.profiles from authenticated;
grant update (username, display_name, avatar_url, share_recipes) on public.profiles to authenticated;

create function public.allowed_avatar(url text) returns boolean
  language sql stable set search_path = public as $$
  select url is null
    or url like 'https://mffybfrcbfotryaeprvm.supabase.co/storage/v1/object/public/avatars/' || auth.uid()::text || '/%'
    or url like 'https://lh_.googleusercontent.com/%';
$$;
grant execute on function public.allowed_avatar(text) to authenticated;

drop policy "you create your own profile" on public.profiles;
create policy "you create your own profile"
  on public.profiles for insert to authenticated
  with check (id = auth.uid() and public.allowed_avatar(avatar_url));
drop policy "you edit your own profile" on public.profiles;
create policy "you edit your own profile"
  on public.profiles for update to authenticated
  using (id = auth.uid()) with check (id = auth.uid() and public.allowed_avatar(avatar_url));

-- 3. are_friends only answers questions about yourself (before, anyone could ask about any pair).
create or replace function public.are_friends(a uuid, b uuid) returns boolean
  language sql stable security definer set search_path = public as $$
  select auth.uid() in (a, b) and exists (
    select 1 from public.friendships
    where status = 'accepted'
      and ((requester = a and addressee = b) or (requester = b and addressee = a))
  );
$$;
revoke all on function public.are_friends(uuid, uuid) from public, anon;
grant execute on function public.are_friends(uuid, uuid) to authenticated;

-- 4. Photos in posts, comments and shared recipes must be your own uploads (your own folder),
--    so nobody can point a post at someone else's private photo.
create function public.own_photo(path text) returns boolean
  language sql stable set search_path = public as $$
  select path is null or path like auth.uid()::text || '/%';
$$;
grant execute on function public.own_photo(text) to authenticated;

drop policy "you post as yourself, only to friends" on public.posts;
create policy "you post as yourself, only to friends"
  on public.posts for insert to authenticated
  with check (
    author = auth.uid()
    and (recipient is null or public.are_friends(author, recipient))
    and public.own_photo(photo_path)
  );

drop policy "you comment as yourself" on public.post_comments;
create policy "you comment as yourself"
  on public.post_comments for insert to authenticated
  with check (
    author = auth.uid()
    and public.can_see_post(post_id)
    and public.own_photo(photo_path)
    and (
      post_comments.parent_id is null
      or exists (
        select 1 from public.post_comments p
        where p.id = post_comments.parent_id and p.post_id = post_comments.post_id
      )
    )
  );

drop policy "you add your own" on public.shared_recipes;
create policy "you add your own"
  on public.shared_recipes for insert to authenticated
  with check (owner = auth.uid() and public.own_photo(photo_path));
drop policy "you change your own" on public.shared_recipes;
create policy "you change your own"
  on public.shared_recipes for update to authenticated
  using (owner = auth.uid()) with check (owner = auth.uid() and public.own_photo(photo_path));
