package com.example.focusflow.ui

import androidx.lifecycle.SavedStateHandle
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.testutil.FakeProjectRepository
import com.example.focusflow.testutil.FakeReminderScheduler
import com.example.focusflow.testutil.FakeSubjectRepository
import com.example.focusflow.testutil.FakeTaskRepository
import com.example.focusflow.testutil.FakeWorkSessionRepository
import com.example.focusflow.testutil.MainDispatcherRule
import com.example.focusflow.testutil.task
import com.example.focusflow.ui.tasks.TaskDetailViewModel
import java.time.Clock
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TaskDetailViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val due = task("a").copy(dueAt = Instant.now().plusSeconds(86_400))
    private val tasks = FakeTaskRepository(listOf(due))
    private val reminders = FakeReminderScheduler()

    private fun viewModel() = TaskDetailViewModel(
        SavedStateHandle(mapOf("taskId" to "a")), tasks, FakeSubjectRepository(), FakeProjectRepository(),
        FakeWorkSessionRepository(), reminders, Clock.systemUTC(),
    )

    @Test
    fun completingCancelsTheReminder() {
        viewModel().setStatus(TaskStatus.DONE)
        assertEquals(0, reminders.scheduled.size)
    }

    @Test
    fun reopeningSchedulesTheReminderAgain() {
        viewModel().setStatus(TaskStatus.TODO)
        assertEquals(1, reminders.scheduled.size)
    }

    @Test
    fun deletingCancelsTheReminder() {
        val vm = viewModel()
        vm.setStatus(TaskStatus.TODO)
        vm.delete {}
        assertEquals(0, reminders.scheduled.size)
    }
}
