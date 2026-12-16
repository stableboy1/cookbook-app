-- Step 3: likes, comments ("I made this" photos too), messages between friends,
-- and "friends can see my recipes".
-- New tables need explicit grants in this project (nothing is granted by default).

-- True when you can see the post (security invoker: the posts rules decide).
create function public.can_see_post(p uuid) returns boolean
  language sql stable security invoker set search_path = public as $$
  select exists (select 1 from public.posts where id = p);
$$;
grant execute on function public.can_see_post(uuid) to authenticated;

-- Likes: one per person per post.
create table public.post_likes (
  post_id uuid not null references public.posts (id) on delete cascade,
  user_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (post_id, user_id)
);
alter table public.post_likes enable row level security;
create policy "likes on posts you can see"
  on public.post_likes for select to authenticated using (public.can_see_post(post_id));
create policy "you like as yourself"
  on public.post_likes for insert to authenticated
  with check (user_id = auth.uid() and public.can_see_post(post_id));
create policy "you take back your own like"
  on public.post_likes for delete to authenticated using (user_id = auth.uid());
grant select, insert, delete on public.post_likes to authenticated;

-- Comments. made_it = an "I made this" reply, usually with a photo.
create table public.post_comments (
  id uuid primary key default gen_random_uuid(),
  post_id uuid not null references public.posts (id) on delete cascade,
  author uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  body text not null default '' check (char_length(body) <= 1000),
  photo_path text,
  made_it boolean not null default false,
  created_at timestamptz not null default now(),
  constraint not_empty check (char_length(body) > 0 or photo_path is not null or made_it)
);
create index post_comments_post on public.post_comments (post_id, created_at);
alter table public.post_comments enable row level security;
create policy "comments on posts you can see"
  on public.post_comments for select to authenticated using (public.can_see_post(post_id));
create policy "you comment as yourself"
  on public.post_comments for insert to authenticated
  with check (author = auth.uid() and public.can_see_post(post_id));
create policy "the writer or the post's author removes a comment"
  on public.post_comments for delete to authenticated
  using (
    author = auth.uid()
    or exists (select 1 from public.posts p where p.id = post_id and p.author = auth.uid())
  );
grant select, insert, delete on public.post_comments to authenticated;

-- "I made this" photos live in post-photos too; readable when you can see the comment.
create policy "you see photos of comments you can see"
  on storage.objects for select to authenticated
  using (
    bucket_id = 'post-photos'
    and exists (select 1 from public.post_comments c where c.photo_path = storage.objects.name)
  );

-- Messages between friends (shown in Chats).
create table public.messages (
  id uuid primary key default gen_random_uuid(),
  sender uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  recipient uuid not null references public.profiles (id) on delete cascade,
  body text not null check (char_length(body) between 1 and 2000),
  created_at timestamptz not null default now(),
  constraint not_to_yourself check (sender <> recipient)
);
create index messages_pair on public.messages (sender, recipient, created_at desc);
create index messages_recipient on public.messages (recipient, created_at desc);
alter table public.messages enable row level security;
create policy "you see your own messages"
  on public.messages for select to authenticated using (auth.uid() in (sender, recipient));
create policy "you write to friends as yourself"
  on public.messages for insert to authenticated
  with check (sender = auth.uid() and public.are_friends(sender, recipient));
create policy "you remove messages you sent"
  on public.messages for delete to authenticated using (sender = auth.uid());
grant select, insert, delete on public.messages to authenticated;

-- "Friends can see my recipes": a copy of your cookbook, only while profiles.share_recipes is on.
create table public.shared_recipes (
  owner uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  local_id bigint not null,
  title text not null check (char_length(title) between 1 and 200),
  recipe jsonb not null default '{}'::jsonb check (octet_length(recipe::text) < 200000),
  photo_path text,
  updated_at bigint not null,
  primary key (owner, local_id)
);
alter table public.shared_recipes enable row level security;
create policy "your own copy, and friends' when they share"
  on public.shared_recipes for select to authenticated
  using (
    owner = auth.uid()
    or (
      public.are_friends(owner, auth.uid())
      and exists (select 1 from public.profiles pr where pr.id = owner and pr.share_recipes)
    )
  );
create policy "you add your own"
  on public.shared_recipes for insert to authenticated with check (owner = auth.uid());
create policy "you change your own"
  on public.shared_recipes for update to authenticated using (owner = auth.uid()) with check (owner = auth.uid());
create policy "you remove your own"
  on public.shared_recipes for delete to authenticated using (owner = auth.uid());
grant select, insert, update, delete on public.shared_recipes to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('recipe-photos', 'recipe-photos', false, 2097152, array['image/jpeg'])
on conflict (id) do nothing;
create policy "you upload recipe photos in your own folder"
  on storage.objects for insert to authenticated
  with check (bucket_id = 'recipe-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "you remove your own recipe photos"
  on storage.objects for delete to authenticated
  using (bucket_id = 'recipe-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "you see recipe photos you may see"
  on storage.objects for select to authenticated
  using (
    bucket_id = 'recipe-photos'
    and (
      (storage.foldername(name))[1] = auth.uid()::text
      or exists (select 1 from public.shared_recipes s where s.photo_path = storage.objects.name)
    )
  );
