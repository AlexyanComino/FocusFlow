# Architecture

FocusFlow is a single-module Android app (Kotlin, Jetpack Compose) following MVVM with a
unidirectional data flow.

## Packages (`com.example.focusflow`)

| Package | Responsibility |
|---|---|
| `core` | Cross-cutting helpers: `UiState`, `DispatcherProvider`. |
| `di` | Hilt modules. |
| `domain` | Models (`domain/model`), repository interfaces (`domain/repository`) and pure business logic such as task filtering. No Android or Supabase imports. |
| `data` | Repository implementations, Supabase DTOs and DTO to domain mappers, one package per feature. |
| `ui/<feature>` | One package per feature: `XxxScreen` (Composable) + `XxxViewModel`. |
| `ui/components` | Reusable Composables (design system). |
| `ui/navigation` | Routes, bottom bar, `NavHost`. |
| `ui/theme` | Material 3 theme. |

Dependencies point inward: `ui -> domain <- data`. ViewModels only talk to `domain` interfaces.

## Conventions

- **DI:** Hilt. Activities use `@AndroidEntryPoint`, ViewModels `@HiltViewModel`, bindings live in `di/`.
- **State:** each ViewModel exposes `StateFlow<UiState<T>>` (or a screen-specific state class). Screens collect it with `collectAsStateWithLifecycle()`.
- **Threading:** never use `Dispatchers.*` directly; inject `DispatcherProvider` so tests can swap it.
- **Navigation:** type-safe routes (`@Serializable` objects/classes in `ui/navigation/Routes.kt`) with Navigation Compose. Bottom bar tabs are declared in `TopLevelDestination`.
- **Strings:** user-facing text goes in `res/values/strings.xml`.
- **Dependencies:** versions are managed in `gradle/libs.versions.toml`.

## Errors and UI states

Repositories return `Result<T>`. Failures are always an `AppError` (`Network`, `AuthExpired`,
`Validation`, `Unknown`): `runCatchingApp` / `Throwable.toAppError()` in `data/remote/ErrorMapping.kt`
translate Supabase and IO exceptions. ViewModels never touch the Supabase client; they expose
`UiState<T>` and screens render it with `UiStateContent` (loading, error + retry), plus `EmptyState`
for empty lists.

## Bottom navigation

Today (what to do now) - Calendar - Focus (timer) - Stats - Profile.
Task, subject and project management screens will be pushed from the Today tab.

## Building locally

Use a JDK 17+ (Android Studio's bundled JBR works):

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```
