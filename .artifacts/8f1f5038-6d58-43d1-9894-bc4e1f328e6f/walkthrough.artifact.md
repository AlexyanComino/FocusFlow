# Walkthrough - Authentication & Real Log Out Flow

Successfully implemented authentication, session management, real log out, sign in/sign up validation, and root navigation routing integrated with the profile branch.

## Changes Made

### 1. Data & Domain Layer (`data/auth/`, `di/`)
- **[AuthStatus.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/data/auth/AuthStatus.kt)**: Created sealed interface (`Loading`, `Authenticated`, `Unauthenticated`).
- **[AuthRepository.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/data/auth/AuthRepository.kt)** & **[AuthRepositoryImpl.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/data/auth/AuthRepositoryImpl.kt)**: Repository communicating with Supabase `Auth` for sign in, sign up, sign out, and session observation.
- **[AuthModule.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/di/AuthModule.kt)**: Hilt module binding `AuthRepository`.

### 2. UI & ViewModel Layer (`ui/auth/`, `ui/profile/`)
- **[AuthViewModel.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/auth/AuthViewModel.kt)**: Manages authentication form state with validation:
  - Name (max 100 chars).
  - Email format validation (`Patterns.EMAIL_ADDRESS`).
  - Password (min 6 chars, visibility toggle).
  - Confirm Password matching validation.
- **[AuthScreen.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/auth/AuthScreen.kt)**: Material 3 Login / Register screen.
- **[ProfileViewModel.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/profile/ProfileViewModel.kt)**: Adds `logout()` calling `authRepository.signOut()`.
- **[ProfileScreen.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/profile/ProfileScreen.kt)**: Links Log Out confirmation to `viewModel.logout()`.

### 3. Navigation & Strings (`ui/navigation/`, `res/values/`)
- **[Routes.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/navigation/Routes.kt)**: Adds `AuthRoute`.
- **[MainViewModel.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/navigation/MainViewModel.kt)**: Exposes `AuthStatus` to root app navigation.
- **[FocusFlowApp.kt](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/java/com/example/focusflow/ui/navigation/FocusFlowApp.kt)**: Root observer routing unauthenticated users to `AuthScreen` and authenticated users to main tabs (`Today`, `Calendar`, `Focus`, `Stats`, `Profile`, `ProfileEdit`).
- **[strings.xml](file:///C:/Users/micjo/Documents/Corée du sud 2026-2027/Cours/mobile/FocusFlow/app/src/main/res/values/strings.xml)**: Adds localized strings for auth forms and validations.
