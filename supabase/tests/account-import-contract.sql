begin;
insert into auth.users(id,aud,role,email,created_at,updated_at) values ('a0102137-0000-4000-8000-000000000001','authenticated','authenticated','import-fixture@example.invalid',now(),now());
set local role authenticated;
select set_config('request.jwt.claim.sub','a0102137-0000-4000-8000-000000000001',true);
do $$ declare a jsonb;b jsonb;s jsonb:='[{"operation_id":"b0102137-0000-4000-8000-000000000001","word_id":0,"snapshot":{"stage":1,"last_studied_at":"2026-10-01T00:00:00Z","due_date":"2026-10-22","rating":"GOT"}}]';begin
 a:=public.load_study_state();assert a->'progress'='[]'::jsonb,'empty account';
 a:=public.merge_guest_progress(0,s);assert jsonb_array_length(a->'progress')=1,'import applied';
 b:=public.merge_guest_progress(0,s);assert a=b,'same operations idempotent';
 begin
  perform public.merge_guest_progress(0,'[{"operation_id":"b0102137-0000-4000-8000-000000000002","word_id":1,"snapshot":{"stage":1,"last_studied_at":"2026-10-01T00:00:00Z","due_date":"2026-10-22","rating":"GOT"}},{"operation_id":"b0102137-0000-4000-8000-000000000003","word_id":2,"snapshot":{"stage":0,"last_studied_at":"9999-01-01T00:00:00Z","due_date":"2026-10-22","rating":"AGAIN"}}]');
  raise exception 'Expected rollback';
 exception when serialization_failure then null;
 end;
 b:=public.load_study_state();assert a=b,'failed import rolled back all words and operation ledger';
end;$$;
rollback;
select 'PASS: atomic account import and idempotent retry; fixtures rolled back' as contract_result;
