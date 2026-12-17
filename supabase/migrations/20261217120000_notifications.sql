-- In-app notifications: likes, comments, replies, "I made this", hearts on comments,
-- friend requests and acceptances, recipes shared with you (Feed or direct) and messages.
-- Rows are only written by the triggers below (security definer); you read and mark your own.

create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  recipient uuid not null references public.profiles (id) on delete cascade,
  actor uuid not null references public.profiles (id) on delete cascade,
  kind text not null check (kind in (
    'like', 'comment', 'reply', 'made_it', 'comment_heart',
    'friend_request', 'friend_accepted', 'post', 'share', 'message'
  )),
  post_id uuid references public.posts (id) on delete cascade,
  comment_id uuid references public.post_comments (id) on delete cascade,
  created_at timestamptz not null default now(),
  read_at timestamptz,
  constraint not_yourself check (recipient <> actor)
);
create index notifications_recipient on public.notifications (recipient, created_at desc);

alter table public.notifications enable row level security;
create policy "you see your own notifications"
  on public.notifications for select to authenticated using (recipient = auth.uid());
create policy "you mark your own notifications read"
  on public.notifications for update to authenticated
  using (recipient = auth.uid()) with check (recipient = auth.uid());
create policy "you clear your own notifications"
  on public.notifications for delete to authenticated using (recipient = auth.uid());
grant select, delete on public.notifications to authenticated;
grant update (read_at) on public.notifications to authenticated;

-- One helper so every trigger skips notifying yourself.
create function public.notify(
  p_recipient uuid, p_actor uuid, p_kind text, p_post uuid default null, p_comment uuid default null
) returns void
  language plpgsql security definer set search_path = public as $$
begin
  if p_recipient is null or p_actor is null or p_recipient = p_actor then
    return;
  end if;
  insert into public.notifications (recipient, actor, kind, post_id, comment_id)
  values (p_recipient, p_actor, p_kind, p_post, p_comment);
end;
$$;
revoke all on function public.notify(uuid, uuid, text, uuid, uuid) from public, anon, authenticated;

-- Likes on a post (taking the like back removes the notification).
create function public.on_post_like() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    perform public.notify((select author from public.posts where id = new.post_id), new.user_id, 'like', new.post_id);
    return new;
  else
    delete from public.notifications
      where kind = 'like' and post_id = old.post_id and actor = old.user_id;
    return old;
  end if;
end;
$$;
create trigger post_like_notify after insert or delete on public.post_likes
  for each row execute function public.on_post_like();

-- Comments, replies and "I made this".
create function public.on_comment() returns trigger
  language plpgsql security definer set search_path = public as $$
declare
  post_author uuid := (select author from public.posts where id = new.post_id);
  parent_author uuid := (select author from public.post_comments where id = new.parent_id);
begin
  if new.parent_id is not null then
    perform public.notify(parent_author, new.author, 'reply', new.post_id, new.id);
  end if;
  -- The post's author hears about every comment, unless the reply already told them.
  if parent_author is distinct from post_author then
    perform public.notify(post_author, new.author, case when new.made_it then 'made_it' else 'comment' end, new.post_id, new.id);
  end if;
  return new;
end;
$$;
create trigger comment_notify after insert on public.post_comments
  for each row execute function public.on_comment();

-- Hearts on a comment.
create function public.on_comment_heart() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    perform public.notify(
      (select author from public.post_comments where id = new.comment_id), new.user_id, 'comment_heart',
      (select post_id from public.post_comments where id = new.comment_id), new.comment_id
    );
    return new;
  else
    delete from public.notifications
      where kind = 'comment_heart' and comment_id = old.comment_id and actor = old.user_id;
    return old;
  end if;
end;
$$;
create trigger comment_heart_notify after insert or delete on public.comment_likes
  for each row execute function public.on_comment_heart();

-- Friend requests and acceptances. A declined or cancelled request removes its notification.
create function public.on_friendship() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    perform public.notify(new.addressee, new.requester, 'friend_request');
    return new;
  elsif tg_op = 'UPDATE' then
    if new.status = 'accepted' and old.status <> 'accepted' then
      delete from public.notifications
        where kind = 'friend_request' and recipient = new.addressee and actor = new.requester;
      perform public.notify(new.requester, new.addressee, 'friend_accepted');
    end if;
    return new;
  else
    delete from public.notifications
      where kind = 'friend_request' and recipient = old.addressee and actor = old.requester;
    return old;
  end if;
end;
$$;
create trigger friendship_notify after insert or update or delete on public.friendships
  for each row execute function public.on_friendship();

-- Recipes: sent to you ('share'), or posted on the Feed for all friends ('post').
create function public.on_post() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if new.recipient is not null then
    perform public.notify(new.recipient, new.author, 'share', new.id);
  else
    insert into public.notifications (recipient, actor, kind, post_id)
    select case when f.requester = new.author then f.addressee else f.requester end, new.author, 'post', new.id
    from public.friendships f
    where f.status = 'accepted' and new.author in (f.requester, f.addressee);
  end if;
  return new;
end;
$$;
create trigger post_notify after insert on public.posts
  for each row execute function public.on_post();

-- Messages: one unread notification per sender is enough (Chats shows the rest).
create function public.on_message() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if not exists (
    select 1 from public.notifications
    where recipient = new.recipient and actor = new.sender and kind = 'message' and read_at is null
  ) then
    perform public.notify(new.recipient, new.sender, 'message');
  end if;
  return new;
end;
$$;
create trigger message_notify after insert on public.messages
  for each row execute function public.on_message();
