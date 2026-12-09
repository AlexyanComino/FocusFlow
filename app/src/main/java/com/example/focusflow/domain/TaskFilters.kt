package com.example.focusflow.domain

import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import java.time.Instant

enum class TaskSort { DUE_DATE, PRIORITY }

/** A null field means "no restriction". */
data class TaskFilter(
    val status: TaskStatus? = null,
    val subjectId: String? = null,
    val projectId: String? = null,
    val type: TaskType? = null,
)

fun Task.isOverdue(now: Instant): Boolean =
    status != TaskStatus.DONE && dueAt != null && dueAt.isBefore(now)

/** Tasks without a due date go last; priority sort is high first, then by due date. */
fun List<Task>.filterAndSort(filter: TaskFilter, sort: TaskSort): List<Task> {
    val byDue = compareBy<Task, Instant?>(nullsLast()) { it.dueAt }
    val comparator = when (sort) {
        TaskSort.DUE_DATE -> byDue
        TaskSort.PRIORITY -> compareByDescending<Task> { it.priority }.then(byDue)
    }
    return filter {
        (filter.status == null || it.status == filter.status) &&
            (filter.subjectId == null || it.subjectId == filter.subjectId) &&
            (filter.projectId == null || it.projectId == filter.projectId) &&
            (filter.type == null || it.type == filter.type)
    }.sortedWith(comparator)
}
