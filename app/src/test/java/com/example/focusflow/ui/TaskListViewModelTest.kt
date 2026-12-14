package com.example.focusflow.ui

import com.example.focusflow.core.AppError
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.PriorityCalculator
import com.example.focusflow.domain.TaskFilter
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.testutil.FakeProjectRepository
import com.example.focusflow.testutil.FakeReminderScheduler
import com.example.focusflow.testutil.FakeSubjectRepository
import com.example.focusflow.testutil.FakeTaskRepository
import com.example.focusflow.testutil.FakeWorkSessionRepository
import com.example.focusflow.testutil.MainDispatcherRule
import com.example.focusflow.testutil.task
import com.example.focusflow.ui.tasks.TaskListViewModel
import java.time.Clock
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TaskListViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val calc = PriorityCalculator(Clock.systemUTC())

    private fun content(vm: TaskListViewModel) = (vm.uiState.value as UiState.Success).data

    @Test
    fun loadsTasks() {
        val vm = TaskListViewModel(FakeTaskRepository(listOf(task("a"), task("b"))), FakeSubjectRepository(), FakeProjectRepository(), calc, FakeWorkSessionRepository(), Clock.systemUTC(), FakeReminderScheduler())
        assertEquals(2, content(vm).tasks.size)
    }

    @Test
    fun loadFailureBecomesError() {
        val tasks = FakeTaskRepository().apply { failure = AppError.Network() }
        val vm = TaskListViewModel(tasks, FakeSubjectRepository(), FakeProjectRepository(), calc, FakeWorkSessionRepository(), Clock.systemUTC(), FakeReminderScheduler())
        assertTrue(vm.uiState.value is UiState.Error)
    }

    @Test
    fun completingUpdatesListImmediately() {
        val a = task("a")
        val vm = TaskListViewModel(FakeTaskRepository(listOf(a)), FakeSubjectRepository(), FakeProjectRepository(), calc, FakeWorkSessionRepository(), Clock.systemUTC(), FakeReminderScheduler())
        vm.setDone(a, true)
        assertEquals(TaskStatus.DONE, content(vm).tasks.single().status)
    }

    @Test
    fun completingATaskCancelsItsReminder() {
        val a = task("a").copy(dueAt = Instant.now().plusSeconds(86_400))
        val reminders = FakeReminderScheduler()
        val vm = TaskListViewModel(FakeTaskRepository(listOf(a)), FakeSubjectRepository(), FakeProjectRepository(), calc, FakeWorkSessionRepository(), Clock.systemUTC(), reminders)
        assertEquals(1, reminders.scheduled.size)
        vm.setDone(a, true)
        assertEquals(0, reminders.scheduled.size)
    }

    @Test
    fun failedCompletionIsReverted() {
        val a = task("a")
        val repo = FakeTaskRepository(listOf(a))
        val vm = TaskListViewModel(repo, FakeSubjectRepository(), FakeProjectRepository(), calc, FakeWorkSessionRepository(), Clock.systemUTC(), FakeReminderScheduler())
        repo.failure = AppError.Network()
        vm.setDone(a, true)
        assertEquals(TaskStatus.TODO, content(vm).tasks.single().status)
    }

    @Test
    fun filterHidesNonMatchingTasksAndSurvivesReload() {
        val vm = TaskListViewModel(
            FakeTaskRepository(listOf(task("a"), task("b", TaskStatus.DONE))),
            FakeSubjectRepository(), FakeProjectRepository(), calc, FakeWorkSessionRepository(), Clock.systemUTC(), FakeReminderScheduler(),
        )
        vm.setFilter(TaskFilter(status = TaskStatus.DONE))
        vm.load()
        assertEquals(listOf("b"), content(vm).visibleTasks.map { it.id })
    }
}
