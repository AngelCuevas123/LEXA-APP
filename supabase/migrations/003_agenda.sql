-- LEXA: agenda personal con recordatorios locales.
-- Ejecutar en Supabase SQL Editor después de las migraciones 001 y 002.

create table if not exists public.lexa_agenda (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references auth.users(id) on delete cascade,
    case_id uuid,
    title text not null check (char_length(trim(title)) between 3 and 180),
    description text,
    due_at timestamptz not null,
    reminder_at timestamptz,
    is_completed boolean not null default false,
    created_at timestamptz not null default now(),
    constraint lexa_agenda_case_owner_fk
        foreign key (case_id, owner_id)
        references public.lexa_cases (id, owner_id)
        on delete cascade,
    constraint lexa_agenda_reminder_before_due
        check (reminder_at is null or reminder_at <= due_at)
);

create index if not exists lexa_agenda_owner_due_idx
    on public.lexa_agenda (owner_id, due_at asc);

create index if not exists lexa_agenda_owner_open_due_idx
    on public.lexa_agenda (owner_id, due_at asc)
    where is_completed = false;

alter table public.lexa_agenda enable row level security;

drop policy if exists "Users manage their own LEXA agenda" on public.lexa_agenda;
create policy "Users manage their own LEXA agenda"
on public.lexa_agenda
for all
to authenticated
using (owner_id = (select auth.uid()))
with check (owner_id = (select auth.uid()));

grant select, insert, update, delete on public.lexa_agenda to authenticated;
