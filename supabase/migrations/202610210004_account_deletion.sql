-- Minimal technical deletion receipts. No email, token, profile or study data is retained.
create table public.account_deletion_receipts(operation_id uuid primary key,owner_hash text not null);
alter table public.account_deletion_receipts enable row level security;
alter table public.account_deletion_receipts force row level security;
revoke all on public.account_deletion_receipts from public,anon,authenticated;
create function public.delete_study_account(p_operation_id uuid) returns boolean language plpgsql security definer set search_path='' as $$
declare v_uid uuid:=auth.uid();v_hash text;v_previous text;
begin
 if v_uid is null then raise exception 'Authentication required' using errcode='28000';end if;
 if p_operation_id is null then raise exception 'Operation required' using errcode='22023';end if;
 v_hash:=encode(sha256(convert_to(v_uid::text,'UTF8')),'hex');
 -- Serialize delete retries of this identity without requiring a surviving study owner row.
 perform pg_advisory_xact_lock(hashtextextended(v_uid::text,0));
 select owner_hash into v_previous from public.account_deletion_receipts where operation_id=p_operation_id;
 if found then
  if v_previous<>v_hash then raise exception 'Operation conflict' using errcode='22023';end if;
  return true;
 end if;
 if not exists(select 1 from auth.users where id=v_uid) then
  if exists(select 1 from public.account_deletion_receipts where owner_hash=v_hash) then
   insert into public.account_deletion_receipts(operation_id,owner_hash) values(p_operation_id,v_hash);return true;
  end if;
  raise exception 'Authentication required' using errcode='28000';
 end if;
 insert into public.account_deletion_receipts(operation_id,owner_hash) values(p_operation_id,v_hash);
 delete from auth.users where id=v_uid;
 return true;
end;$$;
revoke all on function public.delete_study_account(uuid) from public,anon;
grant execute on function public.delete_study_account(uuid) to authenticated;
-- A random 122-bit operation UUID only proves that deletion finished; it grants no data or account access.
create function public.deletion_confirmed(p_operation_id uuid,p_owner_id uuid default null) returns boolean language sql stable security definer set search_path='' as $$
 select exists(select 1 from public.account_deletion_receipts where operation_id=p_operation_id or (p_owner_id is not null and owner_hash=encode(sha256(convert_to(p_owner_id::text,'UTF8')),'hex')))
$$;
revoke all on function public.deletion_confirmed(uuid,uuid) from public;
grant execute on function public.deletion_confirmed(uuid,uuid) to anon,authenticated;
