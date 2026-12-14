# Database schema (Supabase / PostgreSQL)

The backend is a Supabase project: **Supabase Auth** for accounts and **PostgreSQL** for data.
The schema lives in `supabase/migrations/` and is the single source of truth. Never change the
database from the dashboard without adding a migration.

```mermaid
erDiagram
    AUTH_USERS ||--|| PROFILES : has
    AUTH_USERS ||--o{ SUBJECTS : owns
    SUBJECTS |o--o{ PROJECTS : groups
    SUBJECTS |o--o{ TASKS : groups
    PROJECTS |o--o{ TASKS : contains
    TASKS ||--o{ WORK_SESSIONS : "planned / done in"

    PROFILES {
        uuid id PK
        text display_name
        int weekly_goal_minutes
    }
    SUBJECTS {
        uuid id PK
        uuid user_id FK
        text name
        text color
    }
    PROJECTS {
        uuid id PK
        uuid user_id FK
        uuid subject_id FK
        text name
        timestamptz due_at
    }
    TASKS {
        uuid id PK
        uuid user_id FK
        uuid subject_id FK
        uuid project_id FK
        text title
        text notes
        text type
        timestamptz due_at
        text priority
        int estimated_minutes
        text status
        timestamptz completed_at
    }
    WORK_SESSIONS {
        uuid id PK
        uuid user_id FK
        uuid task_id FK
        text status
        timestamptz planned_start
        int planned_minutes
        timestamptz started_at
        int actual_minutes
    }
```

All tables also have `created_at` and `updated_at` (the latter maintained by a trigger).

## Tables

### `profiles`
One row per user, created automatically by a trigger on `auth.users`. `display_name` comes from the
sign-up metadata (`display_name`) or, failing that, the email prefix. `weekly_goal_minutes`
(default 600) is the study goal shown in the statistics.

### `subjects`
`name` (unique per user, case-insensitive) and `color` as `#RRGGBB`.

### `projects`
Groups several tasks, optionally linked to a subject, with an optional `due_at`.

### `tasks`

| Column | Values |
|---|---|
| `type` | `assignment` (default), `exam`, `project` |
| `priority` | `low`, `medium` (default), `high` |
| `status` | `todo` (default), `in_progress`, `done` |
| `estimated_minutes` | integer > 0, default 60 |
| `due_at` | optional (tasks without a deadline are allowed) |
| `completed_at` | **set by a trigger**: filled when `status` becomes `done`, cleared when reopened. Clients should only change `status`. |

### `work_sessions`
A block of work on a task.

| `status` | Meaning | Required columns |
|---|---|---|
| `planned` | Scheduled in the calendar | `planned_start`, `planned_minutes` |
| `completed` | Work actually done (a planned session that was done, or a free focus session) | `started_at`, `actual_minutes` |
| `skipped` | A planned session the user did not do | none |

- Time worked (statistics) = sum of `actual_minutes` of `completed` sessions, grouped by `started_at`.
- Remaining unplanned time of a task = `estimated_minutes` - completed minutes and the planned minutes of sessions that are not over yet.

## Relations and deletion rules

| Deleting... | Effect |
|---|---|
| a user | everything they own is deleted (cascade) |
| a subject | its projects and tasks are kept and unassigned (`subject_id` = null) |
| a project | its tasks are kept and unassigned (`project_id` = null) |
| a task | its work sessions are deleted |

Foreign keys to subjects, projects and tasks are **composite** `(id, user_id)`, so a row can never
reference an object owned by another user, even if its id is known.

## Security (Row Level Security)

- RLS is enabled on every table. The `anon` role has no privileges.
- `subjects`, `projects`, `tasks`, `work_sessions`: signed-in users can select, insert, update and
  delete rows where `user_id = auth.uid()`; inserts and updates cannot assign a row to someone else.
- `profiles`: signed-in users can select and update only their own row (`id = auth.uid()`).
- `user_id` defaults to `auth.uid()`, so the app does not need to send it when inserting.
- Only the **anon key** goes in the app. The `service_role` key must never be shipped or committed.

## Indexes

- `tasks (user_id, due_at)`, `tasks (user_id, status)`
- `work_sessions (user_id, planned_start)`, `work_sessions (user_id, started_at)`
- Indexes on every foreign key column, and a unique `subjects (user_id, lower(name))`.

## Setting up your Supabase project

1. Create a project at <https://supabase.com/dashboard> (PostgreSQL 15 or newer).
2. Apply the migrations, using one of:
   - **Supabase CLI:**
     ```sh
     supabase login
     supabase link --project-ref <your-project-ref>
     supabase db push
     ```
   - **SQL editor:** run the files of `supabase/migrations/` in order (they are timestamped).
3. In *Authentication > Providers*, keep **Email** enabled. For development you may turn off
   *Confirm email* to sign up without a mailbox.
4. In *Project Settings > API*, copy the **Project URL** and the **anon public key**. They are
   used by the app in issue #6 (never commit them).

## Verifying security

`supabase/tests/rls_isolation.sql` creates two fake users and checks isolation, constraints,
triggers and deletion rules. Everything runs in a transaction that is rolled back.

```sh
psql "<database connection string>" -v ON_ERROR_STOP=1 -f supabase/tests/rls_isolation.sql
```

On success the last result is a single row `All RLS and schema checks passed` (psql also prints a
`NOTICE`). Any failed check aborts with an error. You can also paste the file in the Supabase SQL
editor, which only shows the last result.

## Changing the schema

Add a new file in `supabase/migrations/` named `<YYYYMMDDHHMMSS>_<description>.sql`. Do not edit
migrations that have already been applied.
