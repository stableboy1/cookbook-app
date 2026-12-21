-- Profile showcase can also hold your own recipe photos (up to 3 in all), uploaded to your
-- avatars folder (avatars/<you>/showcase/...). Additive: older apps ignore the new column.
alter table public.profiles add column if not exists showcase_recipes jsonb not null default '[]'::jsonb;
alter table public.profiles add constraint showcase_recipes_size
  check (jsonb_typeof(showcase_recipes) = 'array' and jsonb_array_length(showcase_recipes) <= 3);
grant update (showcase_recipes) on public.profiles to authenticated;

-- Each item: a title (short) and a photo from your own showcase folder; nothing else is linked.
create function public.allowed_showcase(items jsonb) returns boolean
  language sql stable set search_path = public as $$
  select not exists (
    select 1 from jsonb_array_elements(coalesce(items, '[]'::jsonb)) e
    where jsonb_typeof(e) <> 'object'
       or char_length(coalesce(e->>'title', '')) > 80
       or coalesce(e->>'photo', '') not like
          'https://mffybfrcbfotryaeprvm.supabase.co/storage/v1/object/public/avatars/' || auth.uid()::text || '/showcase/%'
  );
$$;
grant execute on function public.allowed_showcase(jsonb) to authenticated;

drop policy "you create your own profile" on public.profiles;
create policy "you create your own profile"
  on public.profiles for insert to authenticated
  with check (id = auth.uid() and public.allowed_avatar(avatar_url) and public.allowed_showcase(showcase_recipes));
drop policy "you edit your own profile" on public.profiles;
create policy "you edit your own profile"
  on public.profiles for update to authenticated
  using (id = auth.uid()) with check (id = auth.uid() and public.allowed_avatar(avatar_url) and public.allowed_showcase(showcase_recipes));
