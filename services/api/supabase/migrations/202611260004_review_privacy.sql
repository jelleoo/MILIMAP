-- Add a restrictive policy without dropping/replacing existing constraints or policies.
-- Account nicknames are public only when attached to a public review (or to their owner/admin).
create policy review_authors_with_public_reviews on public.review_authors as restrictive
for select to anon,authenticated using (
    id=(select auth.uid()) or (select public.is_app_admin()) or
    exists(select 1 from public.reviews r where r.user_id=review_authors.id and r.status='PUBLISHED')
);
