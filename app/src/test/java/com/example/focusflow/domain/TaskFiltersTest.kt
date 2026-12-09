package com.example.focusflow.domain

import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskFiltersTest {
    private val now = Instant.parse("2026-01-10T12:00:00Z")

    private fun task(
        id: String,
        dueDays: Long? = null,
        priority: Priority = Priority.MEDIUM,
        status: TaskStatus = TaskStatus.TODO,
        subjectId: String? = null,
        type: TaskType = TaskType.ASSIGNMENT,
    ) = Task(
        id, id, "", type, subjectId, null, dueDays?.let { now.plusSeconds(it * 86_400) },
        priority, 60, status, null,
    )

    @Test
    fun dueDateSortPutsTasksWithoutDueDateLast() {
        val result = listOf(task("none"), task("late", 5), task("soon", 1))
            .filterAndSort(TaskFilter(), TaskSort.DUE_DATE)
        assertEquals(listOf("soon", "late", "none"), result.map { it.id })
    }

    @Test
    fun prioritySortIsHighFirstThenDueDate() {
        val result = listOf(
            task("lowSoon", 1, Priority.LOW),
            task("highLate", 9, Priority.HIGH),
            task("highSoon", 2, Priority.HIGH),
        ).filterAndSort(TaskFilter(), TaskSort.PRIORITY)
        assertEquals(listOf("highSoon", "highLate", "lowSoon"), result.map { it.id })
    }

    @Test
    fun filtersCombine() {
        val result = listOf(
            task("a", subjectId = "math", status = TaskStatus.DONE),
            task("b", subjectId = "math"),
            task("c", subjectId = "art"),
            task("d", subjectId = "math", type = TaskType.EXAM),
        ).filterAndSort(
            TaskFilter(status = TaskStatus.TODO, subjectId = "math", type = TaskType.ASSIGNMENT),
            TaskSort.DUE_DATE,
        )
        assertEquals(listOf("b"), result.map { it.id })
    }

    @Test
    fun overdueIgnoresDoneAndUndatedTasks() {
        assertTrue(task("x", -1).isOverdue(now))
        assertFalse(task("x", 1).isOverdue(now))
        assertFalse(task("x", -1, status = TaskStatus.DONE).isOverdue(now))
        assertFalse(task("x").isOverdue(now))
    }

    @Test
    fun smartSortRanksByScoreAndHidesDone() {
        val scores = mapOf("a" to 0.2, "b" to 0.9, "c" to 0.5, "done" to 1.0)
        val result = listOf(task("a"), task("b"), task("c"), task("done", status = TaskStatus.DONE))
            .filterAndSort(TaskFilter(), TaskSort.SMART) { scores.getValue(it.id) }
        assertEquals(listOf("b", "c", "a"), result.map { it.id })
    }
}
