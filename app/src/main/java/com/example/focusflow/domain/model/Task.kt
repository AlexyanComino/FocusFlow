package com.example.focusflow.domain.model

import java.time.Instant

enum class TaskType { ASSIGNMENT, EXAM, PROJECT }

enum class Priority { LOW, MEDIUM, HIGH }

enum class TaskStatus { TODO, IN_PROGRESS, DONE }

data class Task(
    val id: String,
    val title: String,
    val notes: String,
    val type: TaskType,
    val subjectId: String?,
    val projectId: String?,
    val dueAt: Instant?,
    val priority: Priority,
    val estimatedMinutes: Int,
    val status: TaskStatus,
    val completedAt: Instant?,
)
