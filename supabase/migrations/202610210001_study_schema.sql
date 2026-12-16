-- Apply only to an empty staging project first. No credentials are embedded.
create table public.study_owners (
 owner_id uuid primary key references auth.users(id) on delete cascade,
 progress_epoch bigint not null default 0 check (progress_epoch >= 0),
 revision_counter bigint not null default 0 check (revision_counter >= 0),
 unique(owner_id, progress_epoch)
);
create table public.latest_progress (
 owner_id uuid not null,
 word_id integer not null check (word_id >= 0),
 progress_epoch bigint not null default 0 check (progress_epoch >= 0),
 stage smallint not null check (stage between 0 and 4),
 last_studied_at timestamptz not null check (isfinite(last_studied_at)),
 due_date date not null check (isfinite(due_date)),
 rating text not null check (rating in ('AGAIN','GOT')),
 server_revision bigint not null check (server_revision > 0),
 primary key(owner_id,word_id),
 foreign key(owner_id,progress_epoch) references public.study_owners(owner_id,progress_epoch) on delete cascade,
 check ((rating = 'AGAIN' and stage = 0) or (rating = 'GOT' and stage between 1 and 4))
);
create table public.completed_operations (
 owner_id uuid not null references public.study_owners(owner_id) on delete cascade,
 operation_id uuid not null,
 progress_epoch bigint not null check (progress_epoch >= 0),
 kind text not null check (kind in ('UPSERT','UNDO','RESET')),
 request_hash text not null check (length(request_hash) > 0),
 response jsonb not null check (jsonb_typeof(response) = 'object'),
 created_at timestamptz not null default now(),
 primary key(owner_id,operation_id)
);
alter table public.study_owners enable row level security;
alter table public.study_owners force row level security;
alter table public.latest_progress enable row level security;
alter table public.latest_progress force row level security;
alter table public.completed_operations enable row level security;
alter table public.completed_operations force row level security;
create policy owner_read on public.study_owners for select to authenticated using ((select auth.uid()) = owner_id);
create policy progress_read on public.latest_progress for select to authenticated using ((select auth.uid()) = owner_id);
-- Clients may read their current data. Writes/revisions/epochs/idempotency are RPC-only.
revoke all on public.study_owners,public.latest_progress,public.completed_operations from anon,authenticated;
grant select on public.study_owners,public.latest_progress to authenticated;
