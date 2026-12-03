alter table public.businesses
    add column latitude double precision,
    add column longitude double precision,
    add column phone text,
    add column eligible_target text,
    add column usage_condition text,
    add column verification_method text,
    add column district text;
alter table public.businesses add constraint managed_coordinate_pair check (
    (latitude is null and longitude is null) or
    (latitude is not null and longitude is not null and latitude between -90 and 90 and longitude between -180 and 180)
);
alter table public.businesses add constraint managed_identity check (not managed or id ~ '^cloud_[0-9a-f-]{36}$');
alter table public.businesses add constraint managed_active_evidence check (
    not managed or status <> 'ACTIVE' or
    (source_url is not null and verified_at is not null and source_url ~ '^https://' and verified_at ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
);
grant insert(latitude,longitude,phone,eligible_target,usage_condition,verification_method,district,source_url,verified_at)
    on public.businesses to authenticated;
grant update(latitude,longitude,phone,eligible_target,usage_condition,verification_method,district,source_url,verified_at)
    on public.businesses to authenticated;
create index favorites_business on public.favorites(business_id);
create index reports_business on public.benefit_reports(business_id);
create index reviews_user on public.reviews(user_id);
create index photos_review on public.review_photos(review_id);
create index photos_user on public.review_photos(user_id);
create index flags_review on public.review_flags(review_id);
