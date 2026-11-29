-- Requisito para la llave foránea compuesta de evidencia.
-- id ya es PK; esta restricción permite validar también que el expediente
-- pertenece al mismo usuario que la evidencia.
do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conrelid = 'public.lexa_cases'::regclass
          and conname = 'lexa_cases_id_owner_unique'
    ) then
        alter table public.lexa_cases
            add constraint lexa_cases_id_owner_unique unique (id, owner_id);
    end if;
end
$$;

create table if not exists public.lexa_evidence (
 id uuid primary key default gen_random_uuid(),
 owner_id uuid not null references auth.users(id) on delete cascade,
 case_id uuid not null,
 file_path text not null,
 file_name text not null,
 mime_type text not null default 'application/octet-stream',
 file_size bigint not null default 0,
 sha256 text not null,
 notes text,
 latitude double precision,
 longitude double precision,
 captured_at timestamptz not null default now(),
 created_at timestamptz not null default now(),
 constraint lexa_evidence_case_owner_fk foreign key (case_id, owner_id)
 references public.lexa_cases(id, owner_id) on delete cascade
);
create index if not exists lexa_evidence_owner_created_idx on public.lexa_evidence(owner_id, created_at desc);
create index if not exists lexa_evidence_case_idx on public.lexa_evidence(case_id);
alter table public.lexa_evidence enable row level security;
drop policy if exists "Users manage their own evidence" on public.lexa_evidence;
create policy "Users manage their own evidence" on public.lexa_evidence for all to authenticated
 using (owner_id = auth.uid()) with check (owner_id = auth.uid());
grant select, insert, update, delete on public.lexa_evidence to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('lexa-evidence', 'lexa-evidence', false, 20971520, array['image/jpeg','image/png','image/webp','application/pdf'])
on conflict (id) do nothing;
drop policy if exists "LEXA users upload own evidence" on storage.objects;
create policy "LEXA users upload own evidence" on storage.objects for insert to authenticated
 with check (bucket_id = 'lexa-evidence' and (storage.foldername(name))[1] = auth.uid()::text);
drop policy if exists "LEXA users read own evidence" on storage.objects;
create policy "LEXA users read own evidence" on storage.objects for select to authenticated
 using (bucket_id = 'lexa-evidence' and (storage.foldername(name))[1] = auth.uid()::text);
drop policy if exists "LEXA users delete own evidence" on storage.objects;
create policy "LEXA users delete own evidence" on storage.objects for delete to authenticated
 using (bucket_id = 'lexa-evidence' and (storage.foldername(name))[1] = auth.uid()::text);
