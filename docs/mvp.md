# MVP scope

FocusFlow helps students decide what to work on, plan when to do it, focus while doing it, and see
their progress. Four pillars; each story below maps to the issue(s) that implement it.

## User stories

### 1. Task management
- As a student, I create an account and sign in, so my data follows me. (#9)
- As a student, I edit my display name and weekly study goal. (#10)
- As a student, I group my work by subject (with a colour) and by project. (#11, #12)
- As a student, I add assignments, exams and project tasks with a due date and time, priority and
  estimated time, and I can edit or delete them. (#13)
- As a student, I filter and sort my tasks, tick them off, and see what is overdue. (#14)

### 2. Smart planning
- As a student, I see my open tasks ranked by urgency, importance and effort ("What to do now"). (#17, #18)
- As a student, I see a weekly calendar with deadlines and my planned work sessions. (#19)
- As a student, I split a task into work sessions and see how much is still unplanned. (#20)
- As a student, I get suggestions to catch up on overdue and urgent tasks, which I can accept or dismiss. (#23)

### 3. Focus timer
- As a student, I run a work/break timer on a task that keeps going with the screen off. (#21)
- As a student, my focus time is saved against the task, even if the app is killed. (#22)

### 4. Progress tracking
- As a student, I see time worked, tasks completed and my progress toward the weekly goal. (#24)
- As a student, I see charts of my week, my time per subject and my project progress. (#25)

### Supporting work
Repository layer and error handling (#15), tests (#16, #27, #28), onboarding and empty states (#30),
polish and accessibility (#29), bug bash (#31), release (#32), reminders (#26).

## Task model

| Field | Type | Notes |
|---|---|---|
| title | text | required, at most 200 characters |
| notes | text | optional |
| type | assignment / exam / project | |
| subject | optional reference | deleting a subject unassigns the task |
| project | optional reference | deleting a project unassigns the task |
| due date and time | optional timestamp | |
| priority | low / medium / high | feeds the priority score |
| estimated time | minutes, greater than 0 | |
| status | todo / in progress / done | `completed_at` is set by the database when done |

Work sessions belong to a task and are either planned (start and length), completed (what was really
worked) or skipped. The full schema is in `schema.md`; the ranking formula is in `priority-algorithm.md`.

## Out of scope for the MVP

- Offline mode and sync conflict handling: data lives in Supabase and needs a connection.
- Google sign-in (#33, stretch).
- Reminders after a reboot without reopening the app, and push notifications (#26 covers local reminders only).
- Sharing, collaboration and multiple users per task.
- Recurring tasks, and importing from other calendars.
- Tablet-specific layouts (forms are width-limited, nothing more).
