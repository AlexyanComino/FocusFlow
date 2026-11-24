-- FocusFlow: core schema.
-- Requires PostgreSQL 15+ (ON DELETE SET NULL (column_list)), which all current
-- Supabase projects use.

-- ---------------------------------------------------------------------------
-- Helpers
-- ---------------------------------------------------------------------------

create or replace function public.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

-- ---------------------------------------------------------------------------
-- profiles: one row per auth user (created by a trigger, see later migration)
-- ---------------------------------------------------------------------------

create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  display_name text not null default '' check (char_length(display_name) <= 100),
  weekly_goal_minutes integer not null default 600 check (weekly_goal_minutes >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- ---------------------------------------------------------------------------
-- subjects
-- ---------------------------------------------------------------------------

create table public.subjects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null check (char_length(btrim(name)) between 1 and 100),
  color text not null default '#6750A4' check (color ~ '^#[0-9A-Fa-f]{6}$'),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  -- Target of composite foreign keys: guarantees a row can only reference
  -- rows owned by the same user.
  unique (id, user_id)
);

create unique index subjects_user_id_lower_name_key
  on public.subjects (user_id, lower(name));

-- ---------------------------------------------------------------------------
-- projects
-- ---------------------------------------------------------------------------

create table public.projects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  subject_id uuid,
  name text not null check (char_length(btrim(name)) between 1 and 150),
  due_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (id, user_id),
  -- Deleting a subject keeps the project but unassigns it.
  foreign key (subject_id, user_id)
    references public.subjects (id, user_id)
    on delete set null (subject_id)
);

create index projects_user_id_idx on public.projects (user_id);
create index projects_subject_id_idx on public.projects (subject_id);

-- ---------------------------------------------------------------------------
-- tasks
-- ---------------------------------------------------------------------------

create table public.tasks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  subject_id uuid,
  project_id uuid,
  title text not null check (char_length(btrim(title)) between 1 and 200),
  notes text not null default '',
  type text not null default 'assignment'
    check (type in ('assignment', 'exam', 'project')),
  due_at timestamptz,
  priority text not null default 'medium'
    check (priority in ('low', 'medium', 'high')),
  estimated_minutes integer not null default 60
    check (estimated_minutes > 0),
  status text not null default 'todo'
    check (status in ('todo', 'in_progress', 'done')),
  -- Maintained by trigger: set when status becomes 'done', cleared otherwise.
  completed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (id, user_id),
  -- Deleting a subject or project keeps the task but unassigns it.
  foreign key (subject_id, user_id)
    references public.subjects (id, user_id)
    on delete set null (subject_id),
  foreign key (project_id, user_id)
    references public.projects (id, user_id)
    on delete set null (project_id)
);

create index tasks_user_id_due_at_idx on public.tasks (user_id, due_at);
create index tasks_user_id_status_idx on public.tasks (user_id, status);
create index tasks_subject_id_idx on public.tasks (subject_id);
create index tasks_project_id_idx on public.tasks (project_id);

create or replace function public.set_task_completed_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if new.status = 'done' then
    if new.completed_at is null and tg_op = 'UPDATE' then
      new.completed_at := old.completed_at;
    end if;
    new.completed_at := coalesce(new.completed_at, now());
  else
    new.completed_at := null;
  end if;
  return new;
end;
$$;

-- ---------------------------------------------------------------------------
-- work_sessions: planned work blocks and recorded focus sessions
--
--   planned   -> scheduled in the calendar (planned_start + planned_minutes)
--   completed -> work actually done (started_at + actual_minutes); may or may
--                not have been planned first
--   skipped   -> a planned session the user did not do
-- ---------------------------------------------------------------------------

create table public.work_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  task_id uuid not null,
  status text not null default 'planned'
    check (status in ('planned', 'completed', 'skipped')),
  planned_start timestamptz,
  planned_minutes integer check (planned_minutes > 0),
  started_at timestamptz,
  actual_minutes integer check (actual_minutes >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  foreign key (task_id, user_id)
    references public.tasks (id, user_id)
    on delete cascade,
  constraint work_sessions_planned_fields_check
    check (status <> 'planned' or (planned_start is not null and planned_minutes is not null)),
  constraint work_sessions_completed_fields_check
    check (status <> 'completed' or (started_at is not null and actual_minutes is not null))
);

create index work_sessions_user_id_planned_start_idx
  on public.work_sessions (user_id, planned_start);
create index work_sessions_user_id_started_at_idx
  on public.work_sessions (user_id, started_at);
create index work_sessions_task_id_idx on public.work_sessions (task_id);

-- ---------------------------------------------------------------------------
-- Triggers
-- ---------------------------------------------------------------------------

create trigger profiles_set_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

create trigger subjects_set_updated_at
  before update on public.subjects
  for each row execute function public.set_updated_at();

create trigger projects_set_updated_at
  before update on public.projects
  for each row execute function public.set_updated_at();

create trigger tasks_set_updated_at
  before update on public.tasks
  for each row execute function public.set_updated_at();

create trigger tasks_set_completed_at
  before insert or update on public.tasks
  for each row execute function public.set_task_completed_at();

create trigger work_sessions_set_updated_at
  before update on public.work_sessions
  for each row execute function public.set_updated_at();
