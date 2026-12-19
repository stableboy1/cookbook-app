-- Push notifications. Each phone (Firebase token) or Home Screen web app (Web Push
-- subscription) registers itself through register_push_device. A new notification row
-- calls the "push" Edge Function (supabase/functions/push), which sends it to the
-- recipient's devices once (pushed_at) and removes devices that no longer exist.

create extension if not exists pg_net with schema extensions;

create table public.push_devices (
  -- Firebase token (android) or the Web Push endpoint (web).
  token text primary key check (char_length(token) between 10 and 2000),
  user_id uuid not null references public.profiles (id) on delete cascade,
  platform text not null check (platform in ('android', 'web')),
  -- Web only: the whole subscription (endpoint + keys).
  subscription jsonb check (subscription is null or octet_length(subscription::text) < 4000),
  lang text not null default 'en' check (lang in ('en', 'nl')),
  updated_at timestamptz not null default now()
);
create index push_devices_user on public.push_devices (user_id);
-- Only the functions below and the Edge Function (service role) touch this table.
alter table public.push_devices enable row level security;

-- Registers this device for you. A device that was signed in to another account moves to you.
create function public.register_push_device(
  p_token text, p_platform text, p_subscription jsonb default null, p_lang text default 'en'
) returns void
  language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then
    raise exception 'not signed in';
  end if;
  insert into public.push_devices (token, user_id, platform, subscription, lang, updated_at)
  values (p_token, auth.uid(), p_platform, p_subscription,
          case when p_lang in ('en', 'nl') then p_lang else 'en' end, now())
  on conflict (token) do update
    set user_id = excluded.user_id, platform = excluded.platform,
        subscription = excluded.subscription, lang = excluded.lang, updated_at = now();
end;
$$;
revoke all on function public.register_push_device(text, text, jsonb, text) from public, anon;
grant execute on function public.register_push_device(text, text, jsonb, text) to authenticated;

-- Turning notifications off, or signing out on this device.
create function public.unregister_push_device(p_token text) returns void
  language sql security definer set search_path = public as $$
  delete from public.push_devices where token = p_token and user_id = auth.uid();
$$;
revoke all on function public.unregister_push_device(text) from public, anon;
grant execute on function public.unregister_push_device(text) to authenticated;

-- Each notification is pushed at most once.
alter table public.notifications add column pushed_at timestamptz;

-- After a notification is written: ask the Edge Function to push it (only if the
-- recipient has a device). Never lets a like, comment or message fail.
create function public.on_notification_push() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if exists (select 1 from public.push_devices where user_id = new.recipient) then
    begin
      perform net.http_post(
        url := 'https://mffybfrcbfotryaeprvm.supabase.co/functions/v1/push',
        body := jsonb_build_object('id', new.id),
        headers := '{"Content-Type": "application/json"}'::jsonb
      );
    exception when others then
      raise warning 'push request failed: %', sqlerrm;
    end;
  end if;
  return new;
end;
$$;
revoke all on function public.on_notification_push() from public, anon, authenticated;
create trigger notification_push after insert on public.notifications
  for each row execute function public.on_notification_push();
