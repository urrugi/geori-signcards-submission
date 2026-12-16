const {test,before,after}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');const path=require('node:path');const {PGlite}=require('@electric-sql/pglite');
let db;const A='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',B='bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';
before(async()=>{db=new PGlite();await db.exec(`create role anon;create role authenticated;create schema auth;create table auth.users(id uuid primary key,aud text,role text,email text,created_at timestamptz,updated_at timestamptz);create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;grant usage on schema auth to authenticated,anon;grant execute on function auth.uid() to authenticated,anon;insert into auth.users(id) values ('${A}'),('${B}');`);await db.exec(fs.readFileSync(path.join(__dirname,'../../supabase/migrations/202610210001_study_schema.sql'),'utf8'));});
after(async()=>{await db?.close()});
const admin=async sql=>{await db.exec('reset role');return db.query(sql)};
const user=async(id,sql)=>{await db.exec(`reset role;set role authenticated;set request.jwt.claim.sub='${id}';`);return db.query(sql)};
test('owner RLS prevents A from reading B progress',async()=>{
 await admin(`insert into public.study_owners(owner_id) values ('${A}'),('${B}')`);
 await admin(`insert into public.latest_progress(owner_id,word_id,stage,last_studied_at,due_date,rating,server_revision) values ('${A}',0,1,now(),current_date,'GOT',1),('${B}',1,0,now(),current_date,'AGAIN',1)`);
 const rows=await user(A,'select owner_id,word_id from public.latest_progress');assert.equal(rows.rows.length,1);assert.equal(rows.rows[0].owner_id,A);
 assert.equal((await user(A,`select * from public.study_owners where owner_id='${B}'`)).rows.length,0);
});
test('direct client writes cannot forge owner, revision or epoch',async()=>{
 await assert.rejects(user(A,`insert into public.study_owners(owner_id) values ('${B}')`));
 await assert.rejects(user(A,`update public.latest_progress set server_revision=999 where owner_id='${A}'`));
 await assert.rejects(user(A,`update public.study_owners set progress_epoch=999 where owner_id='${A}'`));
 await assert.rejects(user(A,`delete from public.latest_progress where owner_id='${A}'`));
});
test('anonymous and missing uid cannot read user records',async()=>{
 assert.equal((await user('','select * from public.latest_progress')).rows.length,0);
 await db.exec('reset role;set role anon');await assert.rejects(db.query('select * from public.latest_progress'));
});
test('database rejects invalid stage, rating pair, word, revision and epoch',async()=>{
 const valid={word:'2',stage:'1',rating:"'GOT'",revision:'1',epoch:'0'};
 for(const patch of [{stage:'5'},{stage:'-1'},{rating:"'AGAIN'"},{word:'-1'},{revision:'0'},{epoch:'-1'}]){
  const v={...valid,...patch};await assert.rejects(admin(`insert into public.latest_progress(owner_id,word_id,stage,last_studied_at,due_date,rating,server_revision,progress_epoch) values ('${A}',${v.word},${v.stage},now(),current_date,${v.rating},${v.revision},${v.epoch})`));
 }
});
test('idempotency keys are unique per owner and owner deletion cascades',async()=>{
 const op='cccccccc-cccc-4ccc-8ccc-cccccccccccc';
 await admin(`insert into public.completed_operations(owner_id,operation_id,progress_epoch,kind,request_hash,response) values ('${A}','${op}',0,'UPSERT','hash','{}')`);
 await assert.rejects(admin(`insert into public.completed_operations(owner_id,operation_id,progress_epoch,kind,request_hash,response) values ('${A}','${op}',0,'UPSERT','hash','{}')`));
 await admin(`delete from auth.users where id='${A}'`);
 assert.equal((await admin(`select * from public.latest_progress where owner_id='${A}'`)).rows.length,0);
 assert.equal((await admin(`select * from public.completed_operations where owner_id='${A}'`)).rows.length,0);
});

test('hosted contract fixture fails if progress RLS is disabled',async()=>{
 await db.exec('reset role');await db.exec(fs.readFileSync(path.join(__dirname,'../../supabase/migrations/202610210002_sync_rpc.sql'),'utf8'));
 const script=fs.readFileSync(path.join(__dirname,'../../supabase/tests/staging-contract.sql'),'utf8');
 const good=await db.exec(script);assert.match(good.at(-1).rows[0].contract_result,/^PASS/);
 await db.exec('reset role;alter table public.latest_progress disable row level security');
 try{await assert.rejects(db.exec(script));}finally{await db.exec('rollback;reset role;alter table public.latest_progress enable row level security');}
});
