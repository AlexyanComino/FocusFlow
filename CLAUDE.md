# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

FocusFlow is a student task and study planner: a single-module Android app (Kotlin, Jetpack Compose, Hilt) backed by Supabase (Auth, Postgres with Row Level Security).

## Commands

Use JDK 17+ (Android Studio's bundled JBR works).

```sh
./gradlew assembleDebug lintDebug testDebugUnitTest   # must pass before pushing
./gradlew testDebugUnitTest --tests '*PriorityCalculatorTest'   # one unit test class (append .methodName for one test)
./gradlew connectedDebugAndroidTest                   # UI flow tests on a device or emulator, with in-memory fakes
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.focusflow.flows.CriticalFlowsTest   # one instrumented class (or Class#method)
./gradlew assembleRelease                             # minified; unsigned unless signing.* is configured (see README)
psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f supabase/tests/rls_isolation.sql   # schema and RLS checks, rolled back
```

Supabase credentials come from `local.properties` (`project.url`, `project.anonKey`) or `SUPABASE_URL` / `SUPABASE_ANON_KEY`. Without them the build uses placeholders and network calls fail. Only the anon key goes in the app, never `service_role`.

`RealBackendTest` writes to the real Supabase project and is skipped unless `-Pandroid.testInstrumentationRunnerArguments.realBackend=true`; it needs two pre-created test accounts (see the file header).

## Architecture

MVVM with unidirectional data flow, under `com.example.focusflow`. See `docs/architecture.md`.

- `domain`: models, repository interfaces and pure logic (priority score, plan suggester, timer state, stats, reminders). No Android or Supabase imports.
- `data`: Supabase repository implementations with their DTOs and mappers, plus on-device stores (settings, onboarding). `AuthRepository` is an exception: its interface lives in `data/auth`, not `domain`.
- `ui/<feature>`: `XxxScreen` + `XxxViewModel`. The focus timer (`focus/`) and alarms (`reminders/`) are top-level packages.
- `di`: Hilt modules.

Rules that span files:

- Repositories return `Result<T>` and every failure is an `AppError`; wrap calls in `runCatchingApp` (`data/remote/ErrorMapping.kt`). Input validation happens in the repository.
- ViewModels never touch the Supabase client. They expose `StateFlow<UiState<T>>`, and screens render it with `UiStateContent` / `EmptyState`.
- Inject `DispatcherProvider` instead of using `Dispatchers.*`, and `Clock` instead of reading the system time, so tests can control both.
- `FocusFlowApp` gates on auth status, then onboarding, before the `NavHost` exists. Routes are `@Serializable` types in `ui/navigation/Routes.kt`; bottom tabs are `TopLevelDestination`.
- `FocusTimerController` is a singleton shared by the Focus screen and `FocusTimerService`. It mirrors the running work phase to SharedPreferences so a session survives process death and is uploaded later.
- Reminders are inexact alarms rebuilt each time the task list loads (`TaskListViewModel.load`) and after a task or session changes (`ReminderScheduler.refresh`); they do not survive a reboot.
- User-facing text goes in `res/values/strings.xml`; versions go in `gradle/libs.versions.toml`.

## Tests

Fakes exist twice: `app/src/test/.../testutil/Fakes.kt` for unit tests and `app/src/androidTest/.../fakes/` for UI tests. Changing a repository interface means updating both. `TestRepositoryModule` replaces `AuthModule`, `ProfileModule` and `RepositoryModule`, so bind a new repository in one of those (or add its module to `replaces`).

## Database

`supabase/migrations/` is the source of truth (documented in `docs/schema.md`). Add a new timestamped migration; never edit an applied one or change the schema from the dashboard. `tasks.completed_at` is set by a trigger (clients change only `status`), and `user_id` defaults to `auth.uid()`.

## Git

Branches are `feat/<topic>`, `fix/<topic>` or `chore/<topic>`. Commits follow Conventional Commits (`type(scope): summary`), one per feature or fix. PRs target `main` and use `.github/pull_request_template.md`.
