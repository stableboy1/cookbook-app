-- "Report a problem": friends send a short report (with or without an account), optionally
-- with a screenshot and app details. Only the app's admins (Seppe) can read them; each new
-- report is pushed to the admins' devices. Adds only; nothing existing changes.

-- Admins: add yourself once per server in the Table Editor (app_admins → Insert row → your
-- user id from Authentication → Users). No one can read or change this table from the app.
create table public.app_admins (
  user_id uuid primary key references auth.users (id) on delete cascade
);
alter table public.app_admins enable row level security;

create function public.is_admin() returns boolean
  language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.app_admins where user_id = auth.uid());
$$;
revoke all on function public.is_admin() from public;
grant execute on function public.is_admin() to anon, authenticated;

create table public.problem_reports (
  id uuid primary key default gen_random_uuid(),
  reporter uuid default auth.uid() references auth.users (id) on delete set null,
  message text not null check (char_length(message) between 1 and 4000),
  details text check (char_length(details) <= 20000),
  screenshot_path text check (char_length(screenshot_path) <= 200),
  app_version text check (char_length(app_version) <= 40),
  platform text check (char_length(platform) <= 200),
  created_at timestamptz not null default now(),
  done_at timestamptz,
  pushed_at timestamptz
);
create index problem_reports_created on public.problem_reports (created_at desc);
alter table public.problem_reports enable row level security;

-- Anyone may send one (the reporter is always the signed-in account, or empty).
create policy "anyone sends a report"
  on public.problem_reports for insert to anon, authenticated
  with check (reporter is not distinct from auth.uid());
create policy "admins read reports"
  on public.problem_reports for select to authenticated using (public.is_admin());
create policy "admins mark reports done"
  on public.problem_reports for update to authenticated using (public.is_admin()) with check (public.is_admin());
create policy "admins delete reports"
  on public.problem_reports for delete to authenticated using (public.is_admin());
grant insert (message, details, screenshot_path, app_version, platform) on public.problem_reports to anon, authenticated;
grant select, delete on public.problem_reports to authenticated;
grant update (done_at) on public.problem_reports to authenticated;

-- Screenshots: private; anyone can add one (in a fresh random name), only admins can look.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('problem-reports', 'problem-reports', false, 3145728, array['image/jpeg'])
on conflict (id) do nothing;
create policy "anyone adds a report screenshot"
  on storage.objects for insert to anon, authenticated
  with check (bucket_id = 'problem-reports');
create policy "admins see report screenshots"
  on storage.objects for select to authenticated
  using (bucket_id = 'problem-reports' and public.is_admin());
create policy "admins remove report screenshots"
  on storage.objects for delete to authenticated
  using (bucket_id = 'problem-reports' and public.is_admin());

-- A new report is pushed to the admins (the push function reads it with {"report": id}).
create function public.on_problem_report_push() returns trigger
  language plpgsql security definer set search_path = public as $$
begin
  if exists (select 1 from public.push_devices d join public.app_admins a on a.user_id = d.user_id) then
    begin
      perform net.http_post(
        url := 'https://mffybfrcbfotryaeprvm.supabase.co/functions/v1/push',
        body := jsonb_build_object('report', new.id),
        headers := '{"Content-Type": "application/json"}'::jsonb
      );
    exception when others then
      raise warning 'report push failed: %', sqlerrm;
    end;
  end if;
  return new;
end;
$$;
revoke all on function public.on_problem_report_push() from public, anon, authenticated;
create trigger problem_report_push after insert on public.problem_reports
  for each row execute function public.on_problem_report_push();
