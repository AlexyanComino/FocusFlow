-- FocusFlow: verifies schema constraints, triggers and Row Level Security with
-- two fake users. Safe to run on any database where the migrations have been
-- applied: everything happens in a transaction that is rolled back at the end.
--
-- Run it in the Supabase SQL editor, or locally with:
--   psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f supabase/tests/rls_isolation.sql
--
-- Any failed check raises an exception and aborts the script.

begin;

-- ---------------------------------------------------------------------------
-- Setup (as the migration owner): two users.
-- ---------------------------------------------------------------------------

insert into auth.users (id, email, raw_user_meta_data) values
  ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'alice@example.test', '{"display_name": "Alice"}'),
  ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'bob@example.test', '{}');

do $$
begin
  -- Profile created on sign up, name from metadata or from the email.
  assert (select display_name from public.profiles
          where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') = 'Alice',
    'profile display_name should come from metadata';
  assert (select display_name from public.profiles
          where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb') = 'bob',
    'profile display_name should fall back to the email prefix';
end;
$$;

-- ---------------------------------------------------------------------------
-- Alice creates data. user_id is filled in from auth.uid().
-- ---------------------------------------------------------------------------

set local role authenticated;
select set_config('request.jwt.claims',
  '{"sub": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", "role": "authenticated"}', true);

insert into public.subjects (id, name, color)
  values ('a0000000-0000-0000-0000-000000000001', 'Math', '#FF0000');
insert into public.projects (id, subject_id, name)
  values ('a0000000-0000-0000-0000-000000000002',
          'a0000000-0000-0000-0000-000000000001', 'Thesis');
insert into public.tasks (id, subject_id, project_id, title, due_at, estimated_minutes)
  values ('a0000000-0000-0000-0000-000000000003',
          'a0000000-0000-0000-0000-000000000001',
          'a0000000-0000-0000-0000-000000000002',
          'Chapter 1', now() + interval '2 days', 90);
insert into public.work_sessions (id, task_id, planned_start, planned_minutes)
  values ('a0000000-0000-0000-0000-000000000004',
          'a0000000-0000-0000-0000-000000000003', now() + interval '1 day', 45);

do $$
begin
  assert (select user_id from public.tasks) = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'user_id should default to auth.uid()';

  -- completed_at is maintained by trigger.
  assert (select completed_at from public.tasks) is null,
    'completed_at should be null for an open task';
  update public.tasks set status = 'done';
  assert (select completed_at from public.tasks) is not null,
    'completed_at should be set when the task is done';
  update public.tasks set status = 'todo';
  assert (select completed_at from public.tasks) is null,
    'completed_at should be cleared when the task is reopened';

  -- Alice sees exactly her own data.
  assert (select count(*) from public.profiles) = 1, 'alice should see only her profile';
  assert (select count(*) from public.subjects) = 1, 'alice should see her subject';
  assert (select count(*) from public.projects) = 1, 'alice should see her project';
  assert (select count(*) from public.tasks) = 1, 'alice should see her task';
  assert (select count(*) from public.work_sessions) = 1, 'alice should see her session';

  -- Check constraints.
  begin
    insert into public.tasks (title, estimated_minutes) values ('Bad', 0);
    raise exception 'estimated_minutes = 0 should be rejected';
  exception when check_violation then null;
  end;
  begin
    insert into public.work_sessions (task_id, status)
      values ('a0000000-0000-0000-0000-000000000003', 'planned');
    raise exception 'planned session without planned_start should be rejected';
  exception when check_violation then null;
  end;
end;
$$;

-- ---------------------------------------------------------------------------
-- Bob must not see or touch anything of Alice.
-- ---------------------------------------------------------------------------

select set_config('request.jwt.claims',
  '{"sub": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb", "role": "authenticated"}', true);

do $$
declare
  affected integer;
begin
  assert (select count(*) from public.profiles) = 1, 'bob should see only his profile';
  assert (select id from public.profiles) = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
    'bob should see his own profile';
  assert (select count(*) from public.subjects) = 0, 'bob must not see alice subjects';
  assert (select count(*) from public.projects) = 0, 'bob must not see alice projects';
  assert (select count(*) from public.tasks) = 0, 'bob must not see alice tasks';
  assert (select count(*) from public.work_sessions) = 0, 'bob must not see alice sessions';

  -- Updates and deletes silently match zero rows.
  update public.tasks set title = 'hacked';
  get diagnostics affected = row_count;
  assert affected = 0, 'bob must not update alice tasks';
  delete from public.subjects;
  get diagnostics affected = row_count;
  assert affected = 0, 'bob must not delete alice subjects';
  update public.profiles set display_name = 'hacked'
    where id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
  get diagnostics affected = row_count;
  assert affected = 0, 'bob must not update alice profile';

  -- Cannot insert rows on behalf of Alice.
  begin
    insert into public.subjects (user_id, name)
      values ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Injected');
    raise exception 'bob must not insert rows owned by alice';
  exception when insufficient_privilege then null;
  end;

  -- Cannot attach his own rows to Alice objects (composite foreign keys).
  begin
    insert into public.tasks (title, subject_id)
      values ('Sneaky', 'a0000000-0000-0000-0000-000000000001');
    raise exception 'bob must not reference alice subjects';
  exception when foreign_key_violation then null;
  end;
  begin
    insert into public.work_sessions (task_id, planned_start, planned_minutes)
      values ('a0000000-0000-0000-0000-000000000003', now(), 30);
    raise exception 'bob must not plan sessions on alice tasks';
  exception when foreign_key_violation then null;
  end;

  -- Cannot move his own rows to Alice.
  insert into public.subjects (id, name) values ('b0000000-0000-0000-0000-000000000001', 'Bio');
  begin
    update public.subjects set user_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'
      where id = 'b0000000-0000-0000-0000-000000000001';
    raise exception 'bob must not reassign rows to alice';
  exception when insufficient_privilege then null;
  end;
end;
$$;

-- ---------------------------------------------------------------------------
-- Anonymous users have no access at all.
-- ---------------------------------------------------------------------------

reset role;
set local role anon;

do $$
begin
  begin
    perform 1 from public.tasks;
    raise exception 'anon must not read tasks';
  exception when insufficient_privilege then null;
  end;
  begin
    perform 1 from public.profiles;
    raise exception 'anon must not read profiles';
  exception when insufficient_privilege then null;
  end;
end;
$$;

-- ---------------------------------------------------------------------------
-- Deleting a subject or project unassigns tasks, deleting a task removes its
-- sessions. Back to Alice.
-- ---------------------------------------------------------------------------

reset role;
set local role authenticated;
select set_config('request.jwt.claims',
  '{"sub": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", "role": "authenticated"}', true);

do $$
begin
  delete from public.subjects where id = 'a0000000-0000-0000-0000-000000000001';
  assert (select subject_id from public.tasks) is null, 'task should be unassigned from the subject';
  assert (select user_id from public.tasks) = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'task should keep its owner after the subject is deleted';
  assert (select project_id from public.tasks) is not null, 'task should keep its project';

  delete from public.projects where id = 'a0000000-0000-0000-0000-000000000002';
  assert (select project_id from public.tasks) is null, 'task should be unassigned from the project';

  delete from public.tasks where id = 'a0000000-0000-0000-0000-000000000003';
  assert (select count(*) from public.work_sessions) = 0, 'sessions should be deleted with their task';
end;
$$;

reset role;

-- ---------------------------------------------------------------------------
-- Deleting a user removes everything they own.
-- ---------------------------------------------------------------------------

delete from auth.users where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

do $$
begin
  assert (select count(*) from public.profiles
          where id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb') = 0,
    'profile should be deleted with the user';
  assert (select count(*) from public.subjects
          where user_id = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb') = 0,
    'subjects should be deleted with the user';
  raise notice 'All RLS and schema checks passed.';
end;
$$;

rollback;

-- Only reached if every check above passed (a failure aborts the script).
-- Shown as the final result in clients that only display the last result set,
-- such as the Supabase SQL editor.
select 'All RLS and schema checks passed' as result;
