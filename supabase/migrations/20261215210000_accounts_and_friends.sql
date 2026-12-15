-- Accounts and friends (step 1 of friends and feed).
-- Row level security: every table is closed by default; the policies below open exactly
-- what the app needs. The app only has the public (publishable) key.

-- Profiles: one per account. Usernames are unique, case-insensitive, and can change.
create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  username text not null,
  display_name text not null default '',
  avatar_url text,
  -- "Friends can see my recipes" (off by default; used in a later step).
  share_recipes boolean not null default false,
  created_at timestamptz not null default now(),
  constraint username_format check (username ~ '^[a-z0-9._]{3,20}$'),
  constraint display_name_length check (char_length(display_name) <= 40)
);
create unique index profiles_username_key on public.profiles (username);

alter table public.profiles enable row level security;

-- Signed-in users can look people up (username search, friend lists).
create policy "profiles are visible to signed-in users"
  on public.profiles for select to authenticated using (true);
create policy "you create your own profile"
  on public.profiles for insert to authenticated with check (id = auth.uid());
create policy "you edit your own profile"
  on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());

-- Friendships: a request from requester to addressee; accepted when the addressee says yes.
create table public.friendships (
  requester uuid not null references public.profiles (id) on delete cascade,
  addressee uuid not null references public.profiles (id) on delete cascade,
  status text not null default 'pending' check (status in ('pending', 'accepted')),
  created_at timestamptz not null default now(),
  primary key (requester, addressee),
  constraint not_yourself check (requester <> addressee)
);
-- Only one friendship per pair, whoever asked.
create unique index friendships_pair_key on public.friendships (least(requester, addressee), greatest(requester, addressee));

alter table public.friendships enable row level security;

create policy "you see your own friendships"
  on public.friendships for select to authenticated
  using (auth.uid() in (requester, addressee));
create policy "you send requests as yourself"
  on public.friendships for insert to authenticated
  with check (requester = auth.uid() and status = 'pending');
create policy "the other person accepts"
  on public.friendships for update to authenticated
  using (addressee = auth.uid()) with check (addressee = auth.uid() and status = 'accepted');
create policy "either person can end it"
  on public.friendships for delete to authenticated
  using (auth.uid() in (requester, addressee));

-- True when two accounts are friends (used by later steps' rules).
create function public.are_friends(a uuid, b uuid) returns boolean
  language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.friendships
    where status = 'accepted'
      and ((requester = a and addressee = b) or (requester = b and addressee = a))
  );
$$;

-- Delete your account: removes the login and, through "on delete cascade", your profile
-- and friendships. The app removes your photos from storage first.
create function public.delete_my_account() returns void
  language sql security definer set search_path = public, auth as $$
  delete from auth.users where id = auth.uid();
$$;
revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;

-- Profile pictures: public files (random names), but only you can write in your own folder.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('avatars', 'avatars', true, 1048576, array['image/jpeg'])
on conflict (id) do nothing;

create policy "you upload your own avatar"
  on storage.objects for insert to authenticated
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "you replace your own avatar"
  on storage.objects for update to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "you remove your own avatar"
  on storage.objects for delete to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
