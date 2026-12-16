-- Step 2: share a recipe to your Feed (all your friends) or straight to one friend.
create table public.posts (
  id uuid primary key default gen_random_uuid(),
  author uuid not null references public.profiles (id) on delete cascade,
  -- null = on the Feed for all your friends; set = sent to this one friend.
  recipient uuid references public.profiles (id) on delete cascade,
  title text not null check (char_length(title) between 1 and 200),
  -- The recipe itself: ingredients, steps, extra info, tags (see PostRecipe in the app).
  recipe jsonb not null default '{}'::jsonb check (octet_length(recipe::text) < 200000),
  photo_path text,
  caption text not null default '' check (char_length(caption) <= 500),
  created_at timestamptz not null default now(),
  constraint not_to_yourself check (recipient is null or recipient <> author)
);
create index posts_author_created on public.posts (author, created_at desc);
create index posts_recipient_created on public.posts (recipient, created_at desc);

alter table public.posts enable row level security;

create policy "you see your posts, your friends' feed posts and posts sent to you"
  on public.posts for select to authenticated
  using (
    author = auth.uid()
    or recipient = auth.uid()
    or (recipient is null and public.are_friends(author, auth.uid()))
  );
create policy "you post as yourself, only to friends"
  on public.posts for insert to authenticated
  with check (
    author = auth.uid()
    and (recipient is null or public.are_friends(author, recipient))
  );
create policy "the author or the recipient can remove a post"
  on public.posts for delete to authenticated
  using (author = auth.uid() or recipient = auth.uid());

grant select, insert, delete on public.posts to authenticated;

-- Post photos: private. You can read a photo only if you can see a post that uses it.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('post-photos', 'post-photos', false, 2097152, array['image/jpeg'])
on conflict (id) do nothing;

create policy "you upload post photos in your own folder"
  on storage.objects for insert to authenticated
  with check (bucket_id = 'post-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "you remove your own post photos"
  on storage.objects for delete to authenticated
  using (bucket_id = 'post-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "you see photos of posts you can see"
  on storage.objects for select to authenticated
  using (
    bucket_id = 'post-photos'
    and (
      (storage.foldername(name))[1] = auth.uid()::text
      or exists (select 1 from public.posts p where p.photo_path = storage.objects.name)
    )
  );
