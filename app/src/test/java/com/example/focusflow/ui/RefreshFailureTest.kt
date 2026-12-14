package com.example.focusflow.ui

import androidx.lifecycle.SavedStateHandle
import com.example.focusflow.core.AppError
import com.example.focusflow.core.UiState
import com.example.focusflow.testutil.FakeProfileRepository
import com.example.focusflow.testutil.FakeProjectRepository
import com.example.focusflow.testutil.FakeReminderScheduler
import com.example.focusflow.testutil.FakeSubjectRepository
import com.example.focusflow.testutil.FakeTaskRepository
import com.example.focusflow.testutil.FakeWorkSessionRepository
import com.example.focusflow.testutil.MainDispatcherRule
import com.example.focusflow.testutil.task
import com.example.focusflow.ui.calendar.CalendarViewModel
import com.example.focusflow.ui.stats.StatsViewModel
import com.example.focusflow.ui.tasks.TaskDetailViewModel
import java.time.Clock
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Screens reload on resume: a network drop must not replace what they already show. */
class RefreshFailureTest {
    @get:Rule val main = MainDispatcherRule()

    private val tasks = FakeTaskRepository(listOf(task("a")))
    private val sessions = FakeWorkSessionRepository()

    private fun offline() {
        tasks.failure = AppError.Network()
    }

    private fun detail() = TaskDetailViewModel(
        SavedStateHandle(mapOf("taskId" to "a")), tasks, FakeSubjectRepository(), FakeProjectRepository(),
        sessions, FakeReminderScheduler(), Clock.systemUTC(),
    )

    private fun stats() = StatsViewModel(
        tasks, sessions, FakeProfileRepository(), FakeSubjectRepository(), FakeProjectRepository(), Clock.systemUTC(),
    )

    private fun calendar() = CalendarViewModel(tasks, sessions, FakeSubjectRepository(), Clock.systemUTC())

    @Test
    fun taskDetailKeepsItsContent() {
        val vm = detail()
        offline()
        vm.load()
        assertTrue(vm.uiState.value is UiState.Success)
    }

    @Test
    fun statsKeepTheirContent() {
        val vm = stats()
        offline()
        vm.load()
        assertTrue(vm.uiState.value is UiState.Success)
    }

    @Test
    fun calendarKeepsTheSameWeek() {
        val vm = calendar()
        offline()
        vm.load()
        assertTrue(vm.uiState.value is UiState.Success)
    }

    @Test
    fun calendarDoesNotShowOneWeekAsAnother() {
        val vm = calendar()
        offline()
        vm.nextWeek()
        assertTrue(vm.uiState.value is UiState.Error)
    }

    @Test
    fun aFirstLoadThatFailsIsAnError() {
        offline()
        assertTrue(detail().uiState.value is UiState.Error)
        assertTrue(stats().uiState.value is UiState.Error)
        assertTrue(calendar().uiState.value is UiState.Error)
    }
}
