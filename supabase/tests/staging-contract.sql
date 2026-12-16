-- Disposable transactional fixtures: no users or study data survive ROLLBACK.
begin;
insert into auth.users(id,aud,role,email,created_at,updated_at) values
 ('a0102100-0000-4000-8000-000000000001','authenticated','authenticated','fixture-a@example.invalid',now(),now()),
 ('a0102100-0000-4000-8000-000000000002','authenticated','authenticated','fixture-b@example.invalid',now(),now());
set local role authenticated;
select set_config('request.jwt.claim.sub','a0102100-0000-4000-8000-000000000001',true);
do $$
declare a jsonb;b jsonb;c jsonb;s jsonb := '{"stage":1,"last_studied_at":"2026-10-01T00:00:00Z","due_date":"2026-10-22","rating":"GOT"}';
begin
 a:=public.sync_progress('b0102100-0000-4000-8000-000000000001',0,'UPSERT',0,s,null);
 assert a->>'status'='APPLIED','initial apply';
 b:=public.sync_progress('b0102100-0000-4000-8000-000000000001',0,'UPSERT',0,s,null);
 assert a=b,'idempotent retry';
 b:=public.sync_progress('b0102100-0000-4000-8000-000000000002',0,'UPSERT',0,jsonb_set(s,'{stage}','3'),null);
 assert b->>'status'='SERVER_WINS' and b->'progress'->>'stage'='1','tie server wins';
 b:=public.sync_progress('b0102100-0000-4000-8000-000000000003',0,'UPSERT',0,jsonb_set(s,'{last_studied_at}','"2026-10-02T00:00:00Z"'),null);
 c:=public.sync_progress('b0102100-0000-4000-8000-000000000004',0,'UNDO',0,null,(a->>'revision')::bigint);
 assert c->>'status'='CONFLICT','stale CAS';
 c:=public.sync_progress('b0102100-0000-4000-8000-000000000005',0,'UNDO',0,null,(b->>'revision')::bigint);
 assert c->'progress'='null'::jsonb,'Undo delete';
 a:=public.sync_progress('b0102100-0000-4000-8000-000000000006',0,'UNDO',0,null,(b->>'revision')::bigint);
 assert a->>'status'='CONFLICT' and a->>'revision'=c->>'revision','delete revision fence';
 s:=jsonb_set(s,'{last_studied_at}',to_jsonb(to_char((clock_timestamp()+interval '6 minutes') at time zone 'UTC','YYYY-MM-DD"T"HH24:MI:SS.US"Z"')));
 a:=public.sync_progress('b0102100-0000-4000-8000-000000000007',0,'UPSERT',1,s,null);
 assert a->>'status'='CLOCK_SKEW','future clock';
 begin
  update public.study_owners set progress_epoch=99;
  raise exception 'Client write unexpectedly allowed';
 exception when insufficient_privilege then null;
 end;
 a:=public.sync_progress('b0102100-0000-4000-8000-000000000008',0,'RESET',null,null,null);
 assert a->>'epoch'='1','reset epoch';
 a:=public.sync_progress('b0102100-0000-4000-8000-000000000009',0,'UPSERT',1,s,null);
 assert a->>'status'='STALE_EPOCH','old epoch rejected';
 s:=jsonb_set(s,'{last_studied_at}','"2026-10-01T00:00:00Z"');
 a:=public.sync_progress('b0102100-0000-4000-8000-000000000010',1,'UPSERT',2,s,null);
 assert a->>'status'='APPLIED','fresh epoch apply';
 assert (select count(*) from public.latest_progress)=1,'A sees own progress';
 assert (select count(*) from public.word_revisions)=1,'A sees own fence';
end;
$$;
select set_config('request.jwt.claim.sub','a0102100-0000-4000-8000-000000000002',true);
do $$ begin
 assert (select count(*) from public.study_owners)=0,'B cannot see A owner';
 assert (select count(*) from public.latest_progress)=0,'B cannot see A progress';
 assert (select count(*) from public.word_revisions)=0,'B cannot see A fence';
end; $$;
rollback;
select 'PASS: hosted PostgreSQL RLS, idempotency, LWW, CAS Undo, clock skew and reset; fixtures rolled back' as contract_result;
