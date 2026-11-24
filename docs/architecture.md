# Architecture

FocusFlow is a single-module Android app (Kotlin, Jetpack Compose) following MVVM with a
unidirectional data flow.

## Packages (`com.example.focusflow`)

| Package | Responsibility |
|---|---|
| `core` | Cross-cutting helpers: `UiState`, `DispatcherProvider`. |
| `di` | Hilt modules. |
| `domain` | Pure Kotlin business logic and repository interfaces (no Android imports). Added with the first feature. |
| `data` | Repository implementations, Supabase DTOs and mappers. Added with the first feature. |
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

## Bottom navigation

Today (what to do now) - Calendar - Focus (timer) - Stats - Profile.
Task, subject and project management screens will be pushed from the Today tab.

## Building locally

Use a JDK 17+ (Android Studio's bundled JBR works):

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```
