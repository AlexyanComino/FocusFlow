package com.example.focusflow.ui.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation routes. Add new destinations here. */
@Serializable
data object TodayRoute

@Serializable
data object CalendarRoute

@Serializable
data object FocusRoute

@Serializable
data object StatsRoute

@Serializable
data object ProfileRoute

@Serializable
data object ProfileEditRoute

@Serializable
data object AuthRoute

@Serializable
data object SubjectsRoute

@Serializable
data object ProjectsRoute

@Serializable
data class ProjectDetailRoute(val projectId: String)

@Serializable
data class TaskFormRoute(val taskId: String? = null)

@Serializable
data class TaskDetailRoute(val taskId: String)
