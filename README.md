# FocusFlow

[![CI](https://github.com/AlexyanComino/FocusFlow/actions/workflows/ci.yml/badge.svg)](https://github.com/AlexyanComino/FocusFlow/actions/workflows/ci.yml)

**A smart study planner designed to help students organize their workload, manage deadlines, and improve their productivity.**

## Overview

FocusFlow is a native Android productivity application designed for students who want to manage their academic workload more efficiently.

The application allows users to organize their tasks, track upcoming deadlines, plan study sessions, and monitor their progress through a simple and intuitive interface.

The main goal is to help students stay organized, prioritize their work, and develop better study habits.

## Features

### User Management
- User registration and authentication.
- Personal user profiles.
- Account management.

### Task Management
- Create, edit, and delete tasks.
- Organize tasks by subject or project.
- Set deadlines and priorities.
- Estimate the time required for each task.
- Track task completion status.

### Study Planning
- Weekly study planner.
- Calendar view of upcoming deadlines.
- Schedule study sessions.
- Prioritize tasks based on urgency and importance.

### Productivity Tracking
- Track completed tasks.
- Monitor time spent studying.
- Visualize productivity statistics.
- Track overall progress.

## Tech Stack

| Component | Technology |
|---|---|
| IDE | Android Studio |
| Programming Language | Kotlin |
| UI Framework | Jetpack Compose |
| Build System | Gradle |
| Version Control | Git & GitHub |
| Backend / Database | Supabase (Auth, PostgreSQL) |

## Prerequisites

Before running the project, make sure you have:

- Android Studio installed.
- Android SDK installed.
- A compatible JDK version for the project's Gradle configuration.
- Git installed.
- An Android emulator or a physical Android device.

## Getting Started

### Installation

1. Clone the repository:

```bash
git clone <repository-url>
```

2. Open Android Studio.

3. Select **Open** and choose the cloned `FocusFlow` project directory.

4. Wait for Gradle synchronization to complete.

5. Connect an Android device or start an emulator.

6. Click **Run** in Android Studio to build and launch the application.

### Supabase Configuration

Add your Supabase project URL and public **anon** key to `local.properties` at the project root. This file is ignored by Git and must never be committed.

```properties
project.url=https://<project-ref>.supabase.co
project.anonKey=<anon-key>
```

The `SUPABASE_URL` and `SUPABASE_ANON_KEY` environment variables are used as a fallback. Without either, the project still builds with placeholder values, but network calls fail.

Never use the `service_role` key in the app. Data access is enforced by Row Level Security.

To check the connection, start an emulator or connect a device, then run:

```bash
./gradlew connectedDebugAndroidTest
```

## Development

The project is developed collaboratively using Git and GitHub.

Development practices include:
- Feature-based development.
- Git branches for individual features.
- Pull requests for code integration.
- Regular commits and code reviews.

## Project Goals

FocusFlow aims to provide students with a practical tool to:

- Reduce academic workload stress through better organization.
- Avoid missing important deadlines.
- Improve time management.
- Build consistent study habits.
- Understand and track their productivity.

## Team

Developed as part of a university group project at **Chung-Ang University (CAU)**.

| [Alexyan Comino](https://github.com/AlexyanComino)<br/><img src="https://avatars.githubusercontent.com/u/145331436?v=4" width=92> | [Julien Sery](https://github.com/jserygit)<br/><img src="https://avatars.githubusercontent.com/u/145333959?v=4" width=92> | [Aymeric Jouannet-Mimy](https://github.com/aymericJM)<br/><img src="https://avatars.githubusercontent.com/u/146735159?v=4" width=92> |
|:---:|:---:|:---:|

---

*FocusFlow — Plan smarter. Study better.*