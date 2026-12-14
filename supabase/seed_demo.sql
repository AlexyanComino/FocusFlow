-- Fills one demo account with a believable study history, dated relative to the day you run it.
--
-- 1. Sign up in the app with an email that starts with "demo".
-- 2. Set demo_email (and tz) below, then run this file in the Supabase SQL editor.
--
-- Running it again REPLACES that account's subjects, projects, tasks and sessions.

do $$
declare
  demo_email constant text := 'demo@focusflow.app';
  tz constant text := 'Asia/Seoul';

  today timestamp := date_trunc('day', now() at time zone tz);
  uid uuid;
  math uuid := gen_random_uuid();
  physics uuid := gen_random_uuid();
  lit uuid := gen_random_uuid();
  lab uuid := gen_random_uuid();
  exam uuid := gen_random_uuid();
  t uuid;
  r record;
begin
  -- The guard against wiping a real account.
  if demo_email not like 'demo%' then
    raise exception 'demo_email must start with "demo"';
  end if;
  select id into uid from auth.users where lower(email) = lower(demo_email);
  if uid is null then
    raise exception 'No account for %: sign up in the app first', demo_email;
  end if;

  delete from public.tasks where user_id = uid; -- sessions cascade
  delete from public.projects where user_id = uid;
  delete from public.subjects where user_id = uid;
  update public.profiles set display_name = 'Demo Student', weekly_goal_minutes = 600 where id = uid;

  insert into public.subjects (id, user_id, name, color) values
    (math, uid, 'Mathematics', '#4A90E2'),
    (physics, uid, 'Physics', '#D0021B'),
    (lit, uid, 'Literature', '#7ED321');

  insert into public.projects (id, user_id, subject_id, name, due_at) values
    (lab, uid, physics, 'Physics lab report', (today + interval '6 days 18 hours') at time zone tz);

  -- Open work. due = offset from today at 00:00.
  insert into public.tasks (id, user_id, subject_id, project_id, title, type, due_at, priority, estimated_minutes)
  select v.id, uid, v.subject, v.project, v.title, v.type, (today + v.due) at time zone tz, v.priority, v.minutes
  from (values
    (exam, math, null::uuid, 'Calculus midterm exam', 'exam', interval '2 days 9 hours', 'high', 240),
    (gen_random_uuid(), math, null, 'Problem set 7', 'assignment', interval '-1 minute', 'medium', 90),
    (gen_random_uuid(), physics, lab, 'Lab report: pendulum', 'project', interval '23 hours', 'high', 120),
    (gen_random_uuid(), lit, null, 'Read chapters 4 to 6', 'assignment', interval '4 days 12 hours', 'low', 150),
    (gen_random_uuid(), lit, null, 'Essay outline', 'assignment', interval '5 days 10 hours', 'medium', 60)
  ) as v(id, subject, project, title, type, due, priority, minutes);

  insert into public.work_sessions (user_id, task_id, planned_start, planned_minutes) values
    (uid, exam, (today + interval '18 hours') at time zone tz, 90),
    (uid, exam, (today + interval '1 day 14 hours') at time zone tz, 90);

  -- Finished and timed tasks. Mathematics runs about 1.4x over its estimates, which is what
  -- makes the app suggest a longer time for the next maths task (it needs 3 such tasks).
  -- One session per day over the last 6 days also gives the streak and the weekly chart.
  for r in
    select * from (values
      (math, null::uuid, 'Trigonometry sheet', 60, 85, 5),
      (math, null, 'Probability quiz prep', 60, 90, 4),
      (math, null, 'Vectors exercises', 60, 80, 3),
      (math, null, 'Linear algebra homework', 90, 120, 2),
      (physics, lab, 'Quantum worksheet', 45, 50, 1),
      (lit, null, 'Poetry commentary', 60, 55, 0)
    ) as v(subject, project, title, estimated, actual, days_ago)
  loop
    t := gen_random_uuid();
    insert into public.tasks
      (id, user_id, subject_id, project_id, title, due_at, estimated_minutes, status, completed_at)
    values
      (t, uid, r.subject, r.project, r.title, (today - make_interval(days => r.days_ago) + interval '20 hours') at time zone tz,
       r.estimated, 'done', least((today - make_interval(days => r.days_ago) + interval '17 hours') at time zone tz, now()));
    insert into public.work_sessions (user_id, task_id, status, started_at, actual_minutes)
    values
      (uid, t, 'completed',
       least((today - make_interval(days => r.days_ago) + interval '15 hours') at time zone tz, now()), r.actual);
  end loop;
end;
$$;
