-- One consistent owner snapshot; authenticated identity always comes from auth.uid().
create function public.load_study_state() returns jsonb language plpgsql security definer set search_path='' as $$
declare v_owner uuid:=auth.uid();v_state public.study_owners%rowtype;
begin
 if v_owner is null then raise exception 'Authentication required' using errcode='28000';end if;
 insert into public.study_owners(owner_id) values(v_owner) on conflict do nothing;
 select * into strict v_state from public.study_owners where owner_id=v_owner for update;
 return jsonb_build_object('owner_id',v_owner,'epoch',v_state.progress_epoch,'revision',v_state.revision_counter,
  'progress',coalesce((select jsonb_agg(to_jsonb(p) order by p.word_id) from public.latest_progress p where p.owner_id=v_owner),'[]'::jsonb),
  'fences',coalesce((select jsonb_agg(to_jsonb(f) order by f.word_id) from public.word_revisions f where f.owner_id=v_owner),'[]'::jsonb));
end;$$;
revoke all on function public.load_study_state() from public,anon;
grant execute on function public.load_study_state() to authenticated;

-- All selected guest words either commit together or roll back together.
create function public.merge_guest_progress(p_epoch bigint,p_items jsonb) returns jsonb language plpgsql security definer set search_path='' as $$
declare v_owner uuid:=auth.uid();v_epoch bigint;v_item jsonb;v_result jsonb;
begin
 if v_owner is null then raise exception 'Authentication required' using errcode='28000';end if;
 if p_epoch is null or p_epoch<0 or p_items is null or jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items)>2000 then raise exception 'Invalid import' using errcode='22023';end if;
 insert into public.study_owners(owner_id) values(v_owner) on conflict do nothing;
 select progress_epoch into strict v_epoch from public.study_owners where owner_id=v_owner for update;
 if v_epoch<>p_epoch then raise exception 'Stale epoch' using errcode='40001';end if;
 if exists(select 1 from jsonb_array_elements(p_items) e group by e->>'word_id' having count(*)>1) then raise exception 'Duplicate word' using errcode='22023';end if;
 for v_item in select value from jsonb_array_elements(p_items) loop
  if jsonb_typeof(v_item)<>'object' or not(v_item ?& array['operation_id','word_id','snapshot']) or (select count(*) from jsonb_object_keys(v_item))<>3 or jsonb_typeof(v_item->'word_id')<>'number' or (v_item->>'word_id') !~ '^(0|[1-9][0-9]*)$' or jsonb_typeof(v_item->'operation_id')<>'string' then raise exception 'Invalid import item' using errcode='22023';end if;
  v_result:=public.sync_progress((v_item->>'operation_id')::uuid,p_epoch,'UPSERT',(v_item->>'word_id')::integer,v_item->'snapshot',null);
  if v_result->>'status' not in ('APPLIED','SERVER_WINS') then raise exception 'Import rejected' using errcode='40001';end if;
 end loop;
 return public.load_study_state();
end;$$;
revoke all on function public.merge_guest_progress(bigint,jsonb) from public,anon;
grant execute on function public.merge_guest_progress(bigint,jsonb) to authenticated;
