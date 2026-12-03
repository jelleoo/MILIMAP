-- Issue #252. New isolated project only. No canonical/seed automatic writes.
begin;
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create table private.admin_members (
    user_id uuid primary key references auth.users(id) on delete cascade
);
create function public.is_app_admin() returns boolean
language sql stable security definer set search_path = '' as $$
    select exists(select 1 from private.admin_members where user_id = (select auth.uid()));
$$;
revoke all on function public.is_app_admin() from public;
grant execute on function public.is_app_admin() to anon, authenticated;

create table public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    display_name text not null check (char_length(btrim(display_name)) between 1 and 40),
    military_type text check (military_type in ('ACTIVE','SOCIAL_SERVICE','CAREER','RESERVE','COMPANION')),
    discharge_date date,
    interest_regions text[] not null default '{}',
    interest_categories text[] not null default '{}',
    created_at timestamptz not null default now()
);
create function private.create_profile() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
    insert into public.profiles(id, display_name)
    values(new.id, left(coalesce(nullif(btrim(new.raw_user_meta_data->>'display_name'),''),'전우'),40));
    return new;
end;
$$;
create trigger create_app_profile after insert on auth.users for each row execute function private.create_profile();

-- Only a service-role import may publish an official row. Normal admins may edit
-- operator-managed records, never an imported official record.
create table public.businesses (
    id text primary key check (char_length(id) between 1 and 160),
    name text not null check (char_length(btrim(name)) between 1 and 200),
    address text not null default '',
    category text not null default '기타',
    description text not null default '',
    source_label text not null,
    source_url text,
    verified_at text,
    status text not null default 'NEEDS_VERIFICATION' check (status in ('ACTIVE','NEEDS_VERIFICATION','ENDED')),
    managed boolean not null default false,
    created_at timestamptz not null default now()
);
create table public.reviews (
    id uuid primary key default gen_random_uuid(),
    business_id text not null references public.businesses(id),
    user_id uuid not null references auth.users(id) on delete cascade default auth.uid(),
    rating smallint not null check(rating between 1 and 5),
    content text not null check(char_length(btrim(content)) between 10 and 2000),
    visited_on date not null check(visited_on <= current_date),
    used_benefit text not null default '' check(char_length(used_benefit) <= 200),
    status text not null default 'PUBLISHED' check(status in ('PUBLISHED','HIDDEN')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique(user_id,business_id)
);
create index reviews_business_date on public.reviews(business_id,created_at desc);
create table public.review_photos (
    id uuid primary key default gen_random_uuid(),
    review_id uuid not null references public.reviews(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade default auth.uid(),
    path text not null unique,
    created_at timestamptz not null default now(),
    check (path ~ '^[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}\.jpg$')
);
create index review_photos_review on public.review_photos(review_id);
create function private.guard_photo() returns trigger
language plpgsql security definer set search_path = '' as $$
declare n integer;
begin
    perform pg_advisory_xact_lock(hashtext(new.review_id::text));
    if not exists(select 1 from public.reviews r where r.id=new.review_id and r.user_id=new.user_id) then
        raise exception 'Photo owner mismatch';
    end if;
    if split_part(new.path,'/',1) <> new.user_id::text or split_part(new.path,'/',2) <> new.review_id::text then
        raise exception 'Photo path mismatch';
    end if;
    select count(*) into n from public.review_photos where review_id=new.review_id;
    if n >= 3 then raise exception 'At most three photos'; end if;
    return new;
end;
$$;
create trigger guard_review_photo before insert on public.review_photos for each row execute function private.guard_photo();

create table public.favorites (
    user_id uuid not null references auth.users(id) on delete cascade default auth.uid(),
    business_id text not null references public.businesses(id),
    created_at timestamptz not null default now(),
    primary key(user_id,business_id)
);
create table public.benefit_reports (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade default auth.uid(),
    business_id text references public.businesses(id),
    kind text not null check(kind in ('NEW','ERROR','ENDED')),
    business_name text not null check(char_length(btrim(business_name)) between 1 and 200),
    address text not null default '' check(char_length(address)<=500),
    description text not null check(char_length(btrim(description)) between 5 and 3000),
    source_url text check(source_url is null or (source_url ~ '^https://' and char_length(source_url)<=2000)),
    status text not null default 'SUBMITTED' check(status in ('SUBMITTED','IN_REVIEW','NEEDS_INFO','APPROVED_FOR_RELEASE','REJECTED')),
    moderator_note text not null default '',
    created_at timestamptz not null default now()
);
create index benefit_reports_owner_date on public.benefit_reports(user_id,created_at desc);
create table public.review_flags (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade default auth.uid(),
    review_id uuid not null references public.reviews(id) on delete cascade,
    reason text not null check(char_length(btrim(reason)) between 5 and 500),
    created_at timestamptz not null default now(),
    unique(user_id,review_id)
);
create table public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    title text not null,
    body text not null,
    read_at timestamptz,
    created_at timestamptz not null default now()
);
create index notifications_owner_date on public.notifications(user_id,created_at desc);

alter table public.profiles enable row level security;
alter table public.businesses enable row level security;
alter table public.reviews enable row level security;
alter table public.review_photos enable row level security;
alter table public.favorites enable row level security;
alter table public.benefit_reports enable row level security;
alter table public.review_flags enable row level security;
alter table public.notifications enable row level security;

revoke all on public.profiles, public.businesses, public.reviews, public.review_photos,
    public.favorites, public.benefit_reports, public.review_flags, public.notifications from anon, authenticated;
grant select on public.businesses, public.reviews, public.review_photos to anon, authenticated;
grant select on public.profiles, public.favorites, public.benefit_reports, public.review_flags, public.notifications to authenticated;
grant update(display_name,military_type,discharge_date,interest_regions,interest_categories) on public.profiles to authenticated;
grant insert(id,name,address,category,description,source_label,status,managed) on public.businesses to authenticated;
grant update(name,address,category,description,status) on public.businesses to authenticated;
grant delete on public.businesses to authenticated;
grant insert(id,business_id,user_id,rating,content,visited_on,used_benefit) on public.reviews to authenticated;
grant update(rating,content,visited_on,used_benefit) on public.reviews to authenticated;
grant delete on public.reviews to authenticated;
grant insert, delete on public.review_photos, public.favorites to authenticated;
grant insert(id,user_id,business_id,kind,business_name,address,description,source_url) on public.benefit_reports to authenticated;
grant insert(user_id,review_id,reason) on public.review_flags to authenticated;
grant update(read_at) on public.notifications to authenticated;

create policy profiles_self on public.profiles for select to authenticated using(id=(select auth.uid()));
create policy profiles_self_update on public.profiles for update to authenticated using(id=(select auth.uid())) with check(id=(select auth.uid()));
create policy businesses_read on public.businesses for select to anon,authenticated using(true);
create policy businesses_admin_insert on public.businesses for insert to authenticated with check((select public.is_app_admin()) and managed and source_label='운영팀 직접 등록' and status='NEEDS_VERIFICATION');
create policy businesses_admin_update on public.businesses for update to authenticated using((select public.is_app_admin()) and managed) with check((select public.is_app_admin()) and managed);
create policy businesses_admin_delete on public.businesses for delete to authenticated using((select public.is_app_admin()) and managed);
create policy reviews_read on public.reviews for select to anon,authenticated using(status='PUBLISHED' or user_id=(select auth.uid()) or (select public.is_app_admin()));
create policy reviews_self_insert on public.reviews for insert to authenticated with check(user_id=(select auth.uid()) and status='PUBLISHED');
create policy reviews_self_update on public.reviews for update to authenticated using(user_id=(select auth.uid()) and status='PUBLISHED') with check(user_id=(select auth.uid()) and status='PUBLISHED');
create policy reviews_self_delete on public.reviews for delete to authenticated using(user_id=(select auth.uid()));
create policy photos_read on public.review_photos for select to anon,authenticated using(exists(select 1 from public.reviews r where r.id=review_id and (r.status='PUBLISHED' or r.user_id=(select auth.uid()) or (select public.is_app_admin()))));
create policy photos_insert on public.review_photos for insert to authenticated with check(user_id=(select auth.uid()) and exists(select 1 from public.reviews r where r.id=review_id and r.user_id=(select auth.uid()) and r.status='PUBLISHED'));
create policy photos_delete on public.review_photos for delete to authenticated using(user_id=(select auth.uid()));
create policy favorites_self_select on public.favorites for select to authenticated using(user_id=(select auth.uid()));
create policy favorites_self_insert on public.favorites for insert to authenticated with check(user_id=(select auth.uid()));
create policy favorites_self_delete on public.favorites for delete to authenticated using(user_id=(select auth.uid()));
create policy reports_select on public.benefit_reports for select to authenticated using(user_id=(select auth.uid()) or (select public.is_app_admin()));
create policy reports_insert on public.benefit_reports for insert to authenticated with check(user_id=(select auth.uid()) and status='SUBMITTED' and moderator_note='');
create policy flags_select on public.review_flags for select to authenticated using(user_id=(select auth.uid()) or (select public.is_app_admin()));
create policy flags_insert on public.review_flags for insert to authenticated with check(user_id=(select auth.uid()) and exists(select 1 from public.reviews r where r.id=review_id and r.user_id<>(select auth.uid()) and r.status='PUBLISHED'));
create policy notifications_self on public.notifications for select to authenticated using(user_id=(select auth.uid()));
create policy notifications_read on public.notifications for update to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()));

-- Public projection intentionally exposes only published reviews and a nickname.
-- Profiles themselves (interests/military type/date) remain private.
create view public.review_feed with (security_barrier=true) as
select r.id,r.business_id,r.user_id,r.rating,r.content,r.visited_on,r.used_benefit,r.created_at,
    p.display_name, (select coalesce(jsonb_agg(jsonb_build_object('id',ph.id,'path',ph.path) order by ph.created_at),'[]'::jsonb) from public.review_photos ph where ph.review_id=r.id) as photos
from public.reviews r join public.profiles p on p.id=r.user_id where r.status='PUBLISHED';
create view public.review_summaries with (security_barrier=true) as
select business_id,count(*)::integer as review_count,round(avg(rating),1) as average_rating
from public.reviews where status='PUBLISHED' group by business_id;
revoke all on public.review_feed,public.review_summaries from public;
grant select on public.review_feed,public.review_summaries to anon,authenticated;

create function public.moderate_report(p_id uuid,p_status text,p_note text) returns void
language plpgsql security definer set search_path='' as $$
declare owner uuid;
begin
    if not public.is_app_admin() then raise insufficient_privilege; end if;
    if p_status not in ('IN_REVIEW','NEEDS_INFO','APPROVED_FOR_RELEASE','REJECTED') or char_length(p_note)>1000 then raise exception 'Invalid report decision'; end if;
    update public.benefit_reports set status=p_status,moderator_note=p_note where id=p_id returning user_id into owner;
    if owner is null then raise exception 'Report not found'; end if;
    insert into public.notifications(user_id,title,body) values(owner,'혜택 제보 처리 결과',p_status||' · '||p_note);
end;
$$;
create function public.moderate_review(p_id uuid,p_hidden boolean) returns void
language plpgsql security definer set search_path='' as $$
declare owner uuid;
begin
    if not public.is_app_admin() then raise insufficient_privilege; end if;
    update public.reviews set status=case when p_hidden then 'HIDDEN' else 'PUBLISHED' end,updated_at=now() where id=p_id returning user_id into owner;
    if owner is null then raise exception 'Review not found'; end if;
    insert into public.notifications(user_id,title,body) values(owner,'후기 검수 안내',case when p_hidden then '신고된 후기가 운영팀 검수에 따라 숨김 처리되었습니다.' else '후기가 다시 공개되었습니다.' end);
end;
$$;
revoke all on function public.moderate_report(uuid,text,text),public.moderate_review(uuid,boolean) from public;
grant execute on function public.moderate_report(uuid,text,text),public.moderate_review(uuid,boolean) to authenticated;

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('review-media','review-media',false,5242880,array['image/jpeg']),
      ('business-media','business-media',false,5242880,array['image/jpeg']);
create policy review_storage_insert on storage.objects for insert to authenticated with check(
    bucket_id='review-media' and (storage.foldername(name))[1]=(select auth.uid())::text
    and name ~ '^[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}\.jpg$'
    and exists(select 1 from public.reviews r where r.id::text=(storage.foldername(name))[2] and r.user_id=(select auth.uid()) and r.status='PUBLISHED')
);
create policy review_storage_read on storage.objects for select to anon,authenticated using(
    bucket_id='review-media' and (
      (storage.foldername(name))[1]=(select auth.uid())::text or (select public.is_app_admin())
      or exists(select 1 from public.review_photos ph join public.reviews r on r.id=ph.review_id where ph.path=name and r.status='PUBLISHED')
    )
);
create policy review_storage_delete on storage.objects for delete to authenticated using(bucket_id='review-media' and ((storage.foldername(name))[1]=(select auth.uid())::text or (select public.is_app_admin())));
create policy business_storage_read on storage.objects for select to anon,authenticated using(bucket_id='business-media');
create policy business_storage_insert on storage.objects for insert to authenticated with check(bucket_id='business-media' and (select public.is_app_admin()) and name ~ '^[A-Za-z0-9_-]{1,160}/[0-9a-f-]{36}\.jpg$');
create policy business_storage_delete on storage.objects for delete to authenticated using(bucket_id='business-media' and (select public.is_app_admin()));

-- Owner policies never depend on writable user_metadata or on the first account.
comment on table public.benefit_reports is 'User submissions only; APPROVED_FOR_RELEASE is not automatic canonical publication.';
comment on table private.admin_members is 'Provision manually with explicit approval after verified operator signup. No client write grant.';
commit;
