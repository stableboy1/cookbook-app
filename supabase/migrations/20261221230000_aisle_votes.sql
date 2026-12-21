-- Shopping list aisles learned from Yummi users: when someone moves an item to another aisle,
-- the app sends only the ingredient name and the aisle. Who sent it is not stored: each vote
-- only has a one-way code (a hash of the account and the name) so a person counts once per item.
-- An aisle counts for everyone once 2 people agree on it (and more than on any other aisle),
-- or when an app admin moved it. Additive: older apps never use this.
create table public.aisle_votes (
  name text not null check (char_length(name) between 1 and 60),
  aisle text not null check (aisle in ('PRODUCE', 'MEAT_FISH', 'DAIRY', 'BAKERY', 'PANTRY', 'FROZEN', 'DRINKS', 'OTHER')),
  voter text not null,
  admin boolean not null default false,
  created_at timestamptz not null default now(),
  primary key (name, voter)
);
alter table public.aisle_votes enable row level security;
-- No policies: the table is only reached through the two functions below.

create function public.vote_aisle(item text, choice text) returns void
  language plpgsql security definer set search_path = public as $$
declare
  clean text := lower(trim(item));
begin
  if auth.uid() is null then raise exception 'not signed in'; end if;
  insert into public.aisle_votes (name, aisle, voter, admin)
  values (clean, choice, md5(auth.uid()::text || ':' || clean), public.is_admin())
  on conflict (name, voter) do update set aisle = excluded.aisle, admin = excluded.admin, created_at = now();
end;
$$;
revoke all on function public.vote_aisle(text, text) from public, anon;
grant execute on function public.vote_aisle(text, text) to authenticated;

create function public.shared_aisles() returns table (name text, aisle text)
  language sql stable security definer set search_path = public as $$
  with counts as (
    select v.name, v.aisle, count(*) as votes, bool_or(v.admin) as by_admin
    from public.aisle_votes v group by v.name, v.aisle
  ), ranked as (
    select c.*, row_number() over (partition by c.name order by c.by_admin desc, c.votes desc) as rank,
           count(*) over (partition by c.name) as options,
           lead(c.votes) over (partition by c.name order by c.by_admin desc, c.votes desc) as next_votes
    from counts c
  )
  select r.name, r.aisle from ranked r
  where r.rank = 1 and (r.by_admin or (r.votes >= 2 and r.votes > coalesce(r.next_votes, 0)));
$$;
revoke all on function public.shared_aisles() from public, anon;
grant execute on function public.shared_aisles() to authenticated;
