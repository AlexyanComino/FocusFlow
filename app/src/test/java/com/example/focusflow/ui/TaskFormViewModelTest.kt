package com.example.focusflow.ui

import androidx.lifecycle.SavedStateHandle
import com.example.focusflow.core.AppError
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.testutil.FakeProjectRepository
import com.example.focusflow.testutil.FakeReminderScheduler
import com.example.focusflow.testutil.FakeSubjectRepository
import com.example.focusflow.testutil.FakeTaskRepository
import com.example.focusflow.testutil.FakeWorkSessionRepository
import com.example.focusflow.testutil.MainDispatcherRule
import com.example.focusflow.testutil.task
import com.example.focusflow.ui.tasks.TaskFormViewModel
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TaskFormViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val input = TaskInput("t", "", TaskType.EXAM, null, null, null, Priority.HIGH, 30)

    private val sessions = FakeWorkSessionRepository()

    private fun history() = FakeTaskRepository(
        List(3) { task("$it", TaskStatus.DONE).copy(subjectId = "math") },
    ).also {
        repeat(3) { i ->
            sessions.sessions += WorkSession("s$i", "$i", SessionStatus.COMPLETED, null, null, Instant.EPOCH, 90)
        }
    }

    private fun vm(taskId: String?, repo: FakeTaskRepository) = TaskFormViewModel(
        SavedStateHandle(if (taskId == null) emptyMap() else mapOf("taskId" to taskId)),
        repo, FakeSubjectRepository(), FakeProjectRepository(), sessions, FakeReminderScheduler(),
    )

    @Test
    fun createModeHasNoTask() {
        val state = vm(null, FakeTaskRepository()).uiState.value as UiState.Success
        assertNull(state.data.task)
    }

    @Test
    fun editModeLoadsTask() {
        val state = vm("a", FakeTaskRepository(listOf(task("a", title = "Essay")))).uiState.value as UiState.Success
        assertEquals("Essay", state.data.task?.title)
    }

    @Test
    fun saveCallsRepositoryThenCallback() {
        val repo = FakeTaskRepository()
        var done = false
        vm(null, repo).save(input) { done = true }
        assertTrue(done)
        assertEquals(input, repo.lastInput)
    }

    @Test
    fun loadsTheFactorOfEachSubject() {
        val state = vm(null, history()).uiState.value as UiState.Success
        assertEquals(1.5, state.data.accuracy.getValue("math").factor, 0.001)
    }

    @Test
    fun opensAndSavesWithoutHistory() {
        val repo = history()
        sessions.historyFailure = AppError.Unknown()
        val vm = vm(null, repo)
        assertTrue((vm.uiState.value as UiState.Success).data.accuracy.isEmpty())
        var done = false
        vm.save(input) { done = true }
        assertTrue(done)
    }
}
