-- LEXA: clientes y expedientes
-- Ejecutar en Supabase SQL Editor antes de habilitar el módulo.
-- Cada registro pertenece al usuario autenticado que lo creó.

create extension if not exists pgcrypto;

create table if not exists public.lexa_clients (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references auth.users(id) on delete cascade,
    full_name text not null check (char_length(trim(full_name)) between 2 and 160),
    email text,
    phone text,
    notes text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint lexa_clients_id_owner_unique unique (id, owner_id)
);

create table if not exists public.lexa_cases (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references auth.users(id) on delete cascade,
    client_id uuid not null,
    title text not null check (char_length(trim(title)) between 3 and 180),
    case_number text,
    area text not null default 'General',
    status text not null default 'Activo'
        check (status in ('Activo', 'En pausa', 'Concluido', 'Archivado')),
    description text,
    opened_on date not null default current_date,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint lexa_cases_client_owner_fk
        foreign key (client_id, owner_id)
        references public.lexa_clients (id, owner_id)
        on delete restrict
);

create index if not exists lexa_clients_owner_name_idx
    on public.lexa_clients (owner_id, full_name);

create index if not exists lexa_cases_owner_updated_idx
    on public.lexa_cases (owner_id, updated_at desc);

create index if not exists lexa_cases_client_idx
    on public.lexa_cases (client_id);

create unique index if not exists lexa_cases_owner_case_number_unique
    on public.lexa_cases (owner_id, case_number)
    where case_number is not null and trim(case_number) <> '';

create or replace function public.lexa_set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists lexa_clients_set_updated_at on public.lexa_clients;
create trigger lexa_clients_set_updated_at
before update on public.lexa_clients
for each row execute function public.lexa_set_updated_at();

drop trigger if exists lexa_cases_set_updated_at on public.lexa_cases;
create trigger lexa_cases_set_updated_at
before update on public.lexa_cases
for each row execute function public.lexa_set_updated_at();

alter table public.lexa_clients enable row level security;
alter table public.lexa_cases enable row level security;

drop policy if exists "Users manage their own LEXA clients" on public.lexa_clients;
create policy "Users manage their own LEXA clients"
on public.lexa_clients
for all
to authenticated
using (owner_id = (select auth.uid()))
with check (owner_id = (select auth.uid()));

drop policy if exists "Users manage their own LEXA cases" on public.lexa_cases;
create policy "Users manage their own LEXA cases"
on public.lexa_cases
for all
to authenticated
using (owner_id = (select auth.uid()))
with check (owner_id = (select auth.uid()));

grant select, insert, update, delete on public.lexa_clients to authenticated;
grant select, insert, update, delete on public.lexa_cases to authenticated;
