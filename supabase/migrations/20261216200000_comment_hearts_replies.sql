-- Hearts on comments, and replies to a comment (one level: a reply points at its comment).

alter table public.post_comments
  add column parent_id uuid references public.post_comments (id) on delete cascade;

-- True when you can see the comment (security invoker: the comments rules decide).
create function public.can_see_comment(c uuid) returns boolean
  language sql stable security invoker set search_path = public as $$
  select exists (select 1 from public.post_comments where id = c);
$$;
grant execute on function public.can_see_comment(uuid) to authenticated;

create table public.comment_likes (
  comment_id uuid not null references public.post_comments (id) on delete cascade,
  user_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (comment_id, user_id)
);
alter table public.comment_likes enable row level security;
create policy "hearts on comments you can see"
  on public.comment_likes for select to authenticated using (public.can_see_comment(comment_id));
create policy "you heart as yourself"
  on public.comment_likes for insert to authenticated
  with check (user_id = auth.uid() and public.can_see_comment(comment_id));
create policy "you take back your own heart"
  on public.comment_likes for delete to authenticated using (user_id = auth.uid());
grant select, insert, delete on public.comment_likes to authenticated;

-- A reply must belong to the same post as its comment.
drop policy "you comment as yourself" on public.post_comments;
create policy "you comment as yourself"
  on public.post_comments for insert to authenticated
  with check (
    author = auth.uid()
    and public.can_see_post(post_id)
    and (
      parent_id is null
      or exists (select 1 from public.post_comments p where p.id = parent_id and p.post_id = post_comments.post_id)
    )
  );
