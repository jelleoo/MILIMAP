-- Run only against the isolated MVP project. All fixtures roll back; no email is sent.
begin;
insert into auth.users(id,email,raw_user_meta_data) values
('11111111-1111-4111-8111-111111111111','rls-a@example.invalid','{"display_name":"RLS A","military_type":"ACTIVE","is_admin":true}'),
('22222222-2222-4222-8222-222222222222','rls-b@example.invalid','{"display_name":"RLS B"}');
insert into public.businesses(id,name,source_label) values('rls_fixture','RLS test only','test fixture');
set local role authenticated;
select set_config('request.jwt.claims','{"sub":"11111111-1111-4111-8111-111111111111","role":"authenticated"}',true);
do $$ begin
 if public.is_app_admin() then raise exception 'Metadata must not grant admin'; end if;
 if (select count(*) from public.profiles)<>1 then raise exception 'Private profiles leaked'; end if;
end $$;
insert into public.favorites(business_id) values('rls_fixture');
insert into public.reviews(id,business_id,rating,content,visited_on)
values('33333333-3333-4333-8333-333333333333','rls_fixture',5,'RLS fixture review only',current_date);
insert into public.benefit_reports(id,business_name,kind,description)
values('44444444-4444-4444-8444-444444444444','Fixture','ERROR','RLS fixture report only');
insert into public.review_photos(review_id,path)
select '33333333-3333-4333-8333-333333333333','11111111-1111-4111-8111-111111111111/33333333-3333-4333-8333-333333333333/'||gen_random_uuid()||'.jpg'
from generate_series(1,3);
do $$ begin
 begin
  insert into public.review_photos(review_id,path) values('33333333-3333-4333-8333-333333333333','11111111-1111-4111-8111-111111111111/33333333-3333-4333-8333-333333333333/fourth.jpg');
  raise exception 'Fourth photo was accepted';
 exception when raise_exception then
  if SQLERRM <> 'At most three photos' then raise; end if;
 end;
 begin
  update public.reviews set status='HIDDEN' where id='33333333-3333-4333-8333-333333333333';
  raise exception 'User changed moderation status';
 exception when insufficient_privilege then null; end;
 begin
  perform public.moderate_report('44444444-4444-4444-8444-444444444444','APPROVED_FOR_RELEASE','x');
  raise exception 'Non-admin moderated report';
 exception when insufficient_privilege then null; end;
end $$;
select set_config('request.jwt.claims','{"sub":"22222222-2222-4222-8222-222222222222","role":"authenticated"}',true);
do $$ declare n integer; begin
 if (select count(*) from public.favorites)<>0 then raise exception 'Another user favorites leaked'; end if;
 if (select count(*) from public.benefit_reports)<>0 then raise exception 'Another user reports leaked'; end if;
 if (select count(*) from public.my_review_feed)<>0 then raise exception 'Another user private reviews leaked'; end if;
 update public.reviews set content='Unauthorized replacement' where id='33333333-3333-4333-8333-333333333333';
 get diagnostics n=row_count;
 if n<>0 then raise exception 'Another user modified review'; end if;
 begin
  insert into public.favorites(user_id,business_id) values('11111111-1111-4111-8111-111111111111','rls_fixture');
  raise exception 'Another user favorite write accepted';
 exception when insufficient_privilege then null; end;
 begin
  insert into public.businesses(id,name,source_label,managed) values('cloud_55555555-5555-4555-8555-555555555555','forged','운영팀 직접 등록',true);
  raise exception 'Non-admin business creation accepted';
 exception when insufficient_privilege then null; end;
end $$;
reset role;
insert into private.admin_members(user_id) values('22222222-2222-4222-8222-222222222222');
set local role authenticated;
do $$ begin
 if not public.is_app_admin() then raise exception 'Explicit admin missing'; end if;
 perform public.moderate_report('44444444-4444-4444-8444-444444444444','APPROVED_FOR_RELEASE','Verified in test');
 perform public.moderate_review('33333333-3333-4333-8333-333333333333',true);
 if (select count(*) from public.businesses where id='rls_fixture' and source_label='test fixture')<>1 then raise exception 'Moderation changed canonical business'; end if;
 begin
  update public.businesses set name='forged official' where id='rls_fixture';
  if found then raise exception 'Admin changed imported official row'; end if;
 end;
 begin
  insert into public.businesses(id,name,source_label,managed,latitude)
  values('cloud_55555555-5555-4555-8555-555555555555','partial coordinates','운영팀 직접 등록',true,37.5);
  raise exception 'Partial coordinate accepted';
 exception when check_violation then null; end;
end $$;
reset role;
set local role anon;
select set_config('request.jwt.claims','{"role":"anon"}',true);
do $$ begin
 if (select count(*) from public.review_feed where id='33333333-3333-4333-8333-333333333333')<>0 then raise exception 'Hidden review leaked'; end if;
 if (select count(*) from public.review_summaries where business_id='rls_fixture')<>0 then raise exception 'Hidden rating leaked'; end if;
 if (select count(*) from public.review_photos where review_id='33333333-3333-4333-8333-333333333333')<>0 then raise exception 'Hidden photos leaked'; end if;
 begin
  perform public.moderate_review('33333333-3333-4333-8333-333333333333',false);
  raise exception 'Anonymous moderation allowed';
 exception when insufficient_privilege then null; end;
 begin
  perform id from public.profiles;
  raise exception 'Anonymous profiles allowed';
 exception when insufficient_privilege then null; end;
end $$;
reset role;
rollback;
