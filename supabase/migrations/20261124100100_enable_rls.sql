-- FocusFlow: Row Level Security.
-- Every row belongs to one user and can only be accessed by that user.
-- auth.uid() is wrapped in (select ...) so Postgres evaluates it once per
-- query instead of once per row.

-- ---------------------------------------------------------------------------
-- Privileges: anonymous users get nothing, signed-in users get what they need.
-- ---------------------------------------------------------------------------

revoke all on table
  public.profiles,
  public.subjects,
  public.projects,
  public.tasks,
  public.work_sessions
from anon, authenticated;

grant select, update on table public.profiles to authenticated;
grant select, insert, update, delete on table
  public.subjects,
  public.projects,
  public.tasks,
  public.work_sessions
to authenticated;

-- ---------------------------------------------------------------------------
-- profiles: read and update own row. Rows are created by a trigger on
-- auth.users and removed by the cascade, so there is no insert/delete policy.
-- ---------------------------------------------------------------------------

alter table public.profiles enable row level security;

create policy profiles_select_own on public.profiles
  for select to authenticated
  using (id = (select auth.uid()));

create policy profiles_update_own on public.profiles
  for update to authenticated
  using (id = (select auth.uid()))
  with check (id = (select auth.uid()));

-- ---------------------------------------------------------------------------
-- subjects, projects, tasks, work_sessions: full CRUD on own rows.
-- ---------------------------------------------------------------------------

do $$
declare
  t text;
begin
  foreach t in array array['subjects', 'projects', 'tasks', 'work_sessions']
  loop
    execute format('alter table public.%I enable row level security', t);


    execute format(
      'create policy %I on public.%I for select to authenticated
         using (user_id = (select auth.uid()))',
      t || '_select_own', t);

    execute format(
      'create policy %I on public.%I for insert to authenticated
         with check (user_id = (select auth.uid()))',
      t || '_insert_own', t);

    execute format(
      'create policy %I on public.%I for update to authenticated
         using (user_id = (select auth.uid()))
         with check (user_id = (select auth.uid()))',
      t || '_update_own', t);

    execute format(
      'create policy %I on public.%I for delete to authenticated
         using (user_id = (select auth.uid()))',
      t || '_delete_own', t);
  end loop;
end;
$$;
