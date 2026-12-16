-- Fix: inside the subquery, a bare parent_id meant p.parent_id, so every reply was refused.
drop policy "you comment as yourself" on public.post_comments;
create policy "you comment as yourself"
  on public.post_comments for insert to authenticated
  with check (
    author = auth.uid()
    and public.can_see_post(post_id)
    and (
      post_comments.parent_id is null
      or exists (
        select 1 from public.post_comments p
        where p.id = post_comments.parent_id and p.post_id = post_comments.post_id
      )
    )
  );
