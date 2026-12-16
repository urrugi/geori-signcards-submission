begin;
insert into auth.users(id,aud,role,email,created_at,updated_at) values
 ('a0102140-0000-4000-8000-000000000001','authenticated','authenticated','delete-fixture-a@example.invalid',now(),now()),
 ('a0102140-0000-4000-8000-000000000002','authenticated','authenticated','delete-fixture-b@example.invalid',now(),now());
set local role authenticated;
select set_config('request.jwt.claim.sub','a0102140-0000-4000-8000-000000000001',true);
do $$ begin
 perform public.sync_progress('b0102140-0000-4000-8000-000000000001',0,'UPSERT',0,'{"stage":1,"last_studied_at":"2026-10-01T00:00:00Z","due_date":"2026-10-22","rating":"GOT"}',null);
 assert public.delete_study_account('b0102140-0000-4000-8000-000000000002'),'delete acknowledged';
 assert public.delete_study_account('b0102140-0000-4000-8000-000000000002'),'lost response retry acknowledged';
 assert public.delete_study_account('b0102140-0000-4000-8000-000000000003'),'other device retry acknowledged';
 assert public.delete_study_account('b0102140-0000-4000-8000-000000000004'),'another stale token retry acknowledged';
 assert (select count(*) from public.latest_progress)=0,'progress cascade';
 assert (select count(*) from public.word_revisions)=0,'fence cascade';
 begin
  perform public.load_study_state();raise exception 'Old token resurrected account';
 exception when foreign_key_violation then null;
 end;
end;$$;
reset role;
do $$ begin assert (select count(*) from public.account_deletion_receipts where owner_hash=encode(sha256(convert_to('a0102140-0000-4000-8000-000000000001','UTF8')),'hex'))=1,'bounded technical receipts';end;$$;
set local role authenticated;
select set_config('request.jwt.claim.sub','a0102140-0000-4000-8000-000000000002',true);
do $$ begin
 begin
  perform public.delete_study_account('b0102140-0000-4000-8000-000000000002');raise exception 'Wrong owner reuse succeeded';
 exception when invalid_parameter_value then null;
 end;
 perform public.load_study_state();
end;$$;
set local role anon;
do $$ begin
 assert public.deletion_confirmed('b0102140-0000-4000-8000-000000000002',null),'receipt without token';
 assert public.deletion_confirmed('b0102140-0000-4000-8000-000000000003','a0102140-0000-4000-8000-000000000001'),'other device deletion recovery';
 begin
  perform * from public.account_deletion_receipts;raise exception 'Receipt table exposed';
 exception when insufficient_privilege then null;
 end;
end;$$;
rollback;
select 'PASS: owner deletion, cascade, idempotent receipt and old-uid rejection; fixtures rolled back' as contract_result;
