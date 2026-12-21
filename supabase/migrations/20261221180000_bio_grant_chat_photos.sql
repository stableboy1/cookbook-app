-- Profile updates are limited to listed columns (safety check, Dec 18): allow "About you" too.
grant update (bio) on public.profiles to authenticated;

-- Photos in chats: a message can carry a photo (in post-photos, your own folder).
-- The text stays required, so older app versions show such a message as its text ("📷").
alter table public.messages add column if not exists photo_path text;
create policy "you see photos of your messages"
  on storage.objects for select to authenticated
  using (
    bucket_id = 'post-photos'
    and exists (select 1 from public.messages m where m.photo_path = storage.objects.name)
  );

-- Showcase: up to 3 of your own Feed posts, picked for your profile page (empty = the latest 3).
alter table public.profiles add column if not exists showcase text[] not null default '{}';
alter table public.profiles add constraint showcase_size check (coalesce(array_length(showcase, 1), 0) <= 3);
grant update (showcase) on public.profiles to authenticated;
