-- Nicknames are public; account interests, email and self-declared military type are not.
create table public.review_authors (
    id uuid primary key references public.profiles(id) on delete cascade,
    display_name text not null
);
alter table public.review_authors enable row level security;
revoke all on public.review_authors from public, anon, authenticated;
grant select on public.review_authors to anon, authenticated;
create policy review_authors_read on public.review_authors for select to anon, authenticated using(true);
insert into public.review_authors select id,display_name from public.profiles;
create function private.sync_review_author() returns trigger
language plpgsql security definer set search_path='' as $$
begin
    insert into public.review_authors(id,display_name) values(new.id,new.display_name)
    on conflict(id) do update set display_name=excluded.display_name;
    return new;
end;
$$;
create trigger sync_review_author after insert or update of display_name on public.profiles
for each row execute function private.sync_review_author();

create or replace view public.review_feed with (security_invoker=true,security_barrier=true) as
select r.id,r.business_id,r.user_id,r.rating,r.content,r.visited_on,r.used_benefit,r.created_at,
    p.display_name, (select coalesce(jsonb_agg(jsonb_build_object('id',ph.id,'path',ph.path) order by ph.created_at),'[]'::jsonb) from public.review_photos ph where ph.review_id=r.id) as photos
from public.reviews r join public.review_authors p on p.id=r.user_id where r.status='PUBLISHED';
alter view public.review_summaries set (security_invoker=true);

create view public.my_review_feed with (security_invoker=true,security_barrier=true) as
select r.id,r.business_id,r.user_id,r.rating,r.content,r.visited_on,r.used_benefit,r.created_at,r.status,
    p.display_name, (select coalesce(jsonb_agg(jsonb_build_object('id',ph.id,'path',ph.path) order by ph.created_at),'[]'::jsonb) from public.review_photos ph where ph.review_id=r.id) as photos
from public.reviews r join public.review_authors p on p.id=r.user_id where r.user_id=(select auth.uid());
revoke all on public.my_review_feed from public,anon,authenticated;
grant select on public.my_review_feed to authenticated;

create or replace function private.create_profile() returns trigger
language plpgsql security definer set search_path='' as $$
begin
    insert into public.profiles(id,display_name,military_type)
    values(new.id,left(coalesce(nullif(btrim(new.raw_user_meta_data->>'display_name'),''),'전우'),40),
      case when new.raw_user_meta_data->>'military_type' in ('ACTIVE','SOCIAL_SERVICE','CAREER','RESERVE','COMPANION') then new.raw_user_meta_data->>'military_type' else null end);
    return new;
end;
$$;
revoke all on function private.create_profile(), private.sync_review_author(), private.guard_photo() from public,anon,authenticated;
revoke all on function public.moderate_report(uuid,text,text),public.moderate_review(uuid,boolean) from public,anon,authenticated;
grant execute on function public.moderate_report(uuid,text,text),public.moderate_review(uuid,boolean) to authenticated;
-- Anonymous review RLS needs this boolean check; it exposes no membership list.
revoke all on function public.is_app_admin() from public;
grant execute on function public.is_app_admin() to anon,authenticated;
