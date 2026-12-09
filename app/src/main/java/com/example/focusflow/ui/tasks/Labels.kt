package com.example.focusflow.ui.tasks

import androidx.annotation.StringRes
import com.example.focusflow.R
import com.example.focusflow.domain.TaskSort
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType

@get:StringRes
val TaskType.labelRes: Int
    get() = when (this) {
        TaskType.ASSIGNMENT -> R.string.task_type_assignment
        TaskType.EXAM -> R.string.task_type_exam
        TaskType.PROJECT -> R.string.task_type_project
    }

@get:StringRes
val Priority.labelRes: Int
    get() = when (this) {
        Priority.LOW -> R.string.priority_low
        Priority.MEDIUM -> R.string.priority_medium
        Priority.HIGH -> R.string.priority_high
    }

@get:StringRes
val TaskStatus.labelRes: Int
    get() = when (this) {
        TaskStatus.TODO -> R.string.status_todo
        TaskStatus.IN_PROGRESS -> R.string.status_in_progress
        TaskStatus.DONE -> R.string.status_done
    }

@get:StringRes
val TaskSort.labelRes: Int
    get() = when (this) {
        TaskSort.SMART -> R.string.sort_smart
        TaskSort.DUE_DATE -> R.string.sort_due
        TaskSort.PRIORITY -> R.string.sort_priority
    }

fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}
