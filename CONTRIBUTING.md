# Contributing

## Branches

Name branches `feat/<topic>`, `fix/<topic>` or `chore/<topic>` (no issue number in the name).
Open a pull request against `main`.

## Commits

[Conventional Commits](https://www.conventionalcommits.org): `type(scope): summary`, for example
`feat(tasks): add task filters`. Types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`.
One commit per feature or fix.

## Before pushing

```sh
./gradlew assembleDebug lintDebug testDebugUnitTest
```

Use a JDK 17+ (Android Studio's bundled JBR works). CI runs the same command. Supabase secrets are
not needed to build; see the README to run against a real backend. Architecture notes are in
`docs/architecture.md`.
