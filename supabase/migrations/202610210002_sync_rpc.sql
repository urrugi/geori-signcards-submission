-- Per-word revision survives Undo deletion so a stale Undo cannot succeed later.
create table public.word_revisions (
 owner_id uuid not null references public.study_owners(owner_id) on delete cascade,
 word_id integer not null check (word_id >= 0),
 server_revision bigint not null check (server_revision > 0),
 primary key(owner_id,word_id)
);
alter table public.word_revisions enable row level security;
alter table public.word_revisions force row level security;
create policy revision_read on public.word_revisions for select to authenticated using ((select auth.uid()) = owner_id);
revoke all on public.word_revisions from public,anon,authenticated;
grant select on public.word_revisions to authenticated;

create function public.sync_progress(
 p_operation_id uuid,p_epoch bigint,p_kind text,p_word_id integer,
 p_snapshot jsonb,p_expected_revision bigint default null
) returns jsonb language plpgsql security definer set search_path = '' as $$
declare
 v_owner uuid := auth.uid();
 v_state public.study_owners%rowtype;
 v_current public.latest_progress%rowtype;
 v_operation public.completed_operations%rowtype;
 v_hash text;
 v_revision bigint := 0;
 v_time timestamptz;
 v_due date;
 v_stage smallint;
 v_rating text;
 v_status text;
 v_result jsonb;
begin
 if v_owner is null then raise exception 'Authentication required' using errcode='28000';end if;
 if p_operation_id is null or p_epoch is null or p_epoch<0 or p_kind is null or p_kind not in ('UPSERT','UNDO','RESET') then
  raise exception 'Invalid operation' using errcode='22023';
 end if;
 if p_kind='RESET' then
  if p_word_id is not null or p_snapshot is not null or p_expected_revision is not null then raise exception 'Invalid reset' using errcode='22023';end if;
 else
  if p_word_id is null or p_word_id<0 then raise exception 'Invalid word' using errcode='22023';end if;
  if p_kind='UPSERT' and (p_snapshot is null or p_expected_revision is not null) then raise exception 'Invalid upsert' using errcode='22023';end if;
  if p_kind='UNDO' and (p_expected_revision is null or p_expected_revision<0) then raise exception 'Invalid Undo revision' using errcode='22023';end if;
 end if;
 if p_snapshot is not null then
  if jsonb_typeof(p_snapshot)<>'object' or not(p_snapshot ?& array['stage','last_studied_at','due_date','rating']) or (select count(*) from jsonb_object_keys(p_snapshot))<>4 then raise exception 'Invalid snapshot shape' using errcode='22023';end if;
  if jsonb_typeof(p_snapshot->'stage')<>'number' or (p_snapshot->>'stage') !~ '^[0-4]$' or jsonb_typeof(p_snapshot->'last_studied_at')<>'string' or jsonb_typeof(p_snapshot->'due_date')<>'string' or jsonb_typeof(p_snapshot->'rating')<>'string' then raise exception 'Invalid snapshot fields' using errcode='22023';end if;
  if (p_snapshot->>'last_studied_at') !~ '^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?(Z|[+-]\d{2}:\d{2})$' or (p_snapshot->>'due_date') !~ '^\d{4}-\d{2}-\d{2}$' then raise exception 'Invalid date encoding' using errcode='22023';end if;
  v_stage := (p_snapshot->>'stage')::smallint;v_rating := p_snapshot->>'rating';
  v_time := (p_snapshot->>'last_studied_at')::timestamptz;v_due := (p_snapshot->>'due_date')::date;
  if not isfinite(v_time) or not isfinite(v_due) or not((v_rating='AGAIN' and v_stage=0) or (v_rating='GOT' and v_stage between 1 and 4)) then raise exception 'Invalid learning state' using errcode='22023';end if;
 end if;
 v_hash := encode(sha256(convert_to(jsonb_build_object('epoch',p_epoch,'kind',p_kind,'word',p_word_id,'snapshot',p_snapshot,'expected',p_expected_revision)::text,'UTF8')),'hex');
 insert into public.study_owners(owner_id) values(v_owner) on conflict do nothing;
 -- All operations of one owner serialize under this row lock, including reset.
 select * into strict v_state from public.study_owners where owner_id=v_owner for update;
 select * into v_operation from public.completed_operations where owner_id=v_owner and operation_id=p_operation_id;
 if found then
  if v_operation.request_hash<>v_hash then raise exception 'Operation UUID reused with different request' using errcode='22023';end if;
  return v_operation.response;
 end if;
 select * into v_current from public.latest_progress where owner_id=v_owner and word_id=p_word_id;
 select coalesce((select server_revision from public.word_revisions where owner_id=v_owner and word_id=p_word_id),0) into v_revision;
 if p_epoch<>v_state.progress_epoch then v_status := 'STALE_EPOCH';
 elsif p_kind='RESET' then
  delete from public.latest_progress where owner_id=v_owner;
  delete from public.word_revisions where owner_id=v_owner;
  update public.study_owners set progress_epoch=progress_epoch+1,revision_counter=revision_counter+1 where owner_id=v_owner returning * into v_state;
  v_revision := v_state.revision_counter;v_status := 'RESET';
 elsif p_snapshot is not null and v_time>clock_timestamp()+interval '5 minutes' then v_status := 'CLOCK_SKEW';
 elsif p_kind='UNDO' and p_expected_revision<>v_revision then v_status := 'CONFLICT';
 elsif p_kind='UPSERT' and v_current.last_studied_at is not null and v_time<=v_current.last_studied_at then v_status := 'SERVER_WINS';
 else
  update public.study_owners set revision_counter=revision_counter+1 where owner_id=v_owner returning * into v_state;
  v_revision := v_state.revision_counter;
  insert into public.word_revisions(owner_id,word_id,server_revision) values(v_owner,p_word_id,v_revision) on conflict(owner_id,word_id) do update set server_revision=excluded.server_revision;
  if p_snapshot is null then delete from public.latest_progress where owner_id=v_owner and word_id=p_word_id;
  else
   insert into public.latest_progress(owner_id,word_id,progress_epoch,stage,last_studied_at,due_date,rating,server_revision)
   values(v_owner,p_word_id,v_state.progress_epoch,v_stage,v_time,v_due,v_rating,v_revision)
   on conflict(owner_id,word_id) do update set progress_epoch=excluded.progress_epoch,stage=excluded.stage,last_studied_at=excluded.last_studied_at,due_date=excluded.due_date,rating=excluded.rating,server_revision=excluded.server_revision;
  end if;
  v_status := 'APPLIED';
 end if;
 v_result := jsonb_build_object('status',v_status,'epoch',v_state.progress_epoch,'revision',v_revision,'progress',(select to_jsonb(p) from public.latest_progress p where owner_id=v_owner and word_id=p_word_id));
 insert into public.completed_operations(owner_id,operation_id,progress_epoch,kind,request_hash,response) values(v_owner,p_operation_id,p_epoch,p_kind,v_hash,v_result);
 return v_result;
end;
$$;
revoke all on function public.sync_progress(uuid,bigint,text,integer,jsonb,bigint) from public,anon;
grant execute on function public.sync_progress(uuid,bigint,text,integer,jsonb,bigint) to authenticated;
