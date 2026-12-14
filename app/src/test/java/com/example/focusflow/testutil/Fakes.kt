package com.example.focusflow.testutil

import com.example.focusflow.core.AppError
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.data.auth.AuthStatus
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.repository.WorkSessionRepository
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

fun task(id: String, status: TaskStatus = TaskStatus.TODO, title: String = id) = Task(
    id, title, "", TaskType.ASSIGNMENT, null, null, null, Priority.MEDIUM, 60, status, null,
)

class FakeAuthRepository(var result: Result<Unit> = Result.success(Unit)) : AuthRepository {
    override val authStatus: StateFlow<AuthStatus> = MutableStateFlow(AuthStatus.Unauthenticated)
    var lastSignIn: Pair<String, String>? = null
    override suspend fun signIn(email: String, password: String) = result.also { lastSignIn = email to password }
    override suspend fun signUp(email: String, password: String, name: String) = result
    override suspend fun signInWithGoogle() = result
    var newPassword: String? = null
    override suspend fun changePassword(newPassword: String) = result.onSuccess { this.newPassword = newPassword }
    var resetEmail: String? = null
    override suspend fun sendPasswordReset(email: String) = result.onSuccess { resetEmail = email }
    override val passwordRecovery = MutableStateFlow(false)
    override fun setPasswordRecovery(active: Boolean) { passwordRecovery.value = active }
    var signedOut = false
    override suspend fun signOut() = Result.success(Unit).also { signedOut = true }
}

class FakeTaskRepository(initial: List<Task> = emptyList()) : TaskRepository {
    val tasks = initial.toMutableList()
    var failure: AppError? = null
    var lastInput: TaskInput? = null

    private fun <T> respond(value: () -> T): Result<T> = failure?.let { Result.failure(it) } ?: Result.success(value())

    override suspend fun getTasks(projectId: String?) =
        respond { tasks.filter { projectId == null || it.projectId == projectId } }

    override suspend fun getTask(id: String) = respond { tasks.first { it.id == id } }
    override suspend fun createTask(input: TaskInput) = respond { lastInput = input }
    override suspend fun updateTask(id: String, input: TaskInput) = respond { lastInput = input }
    override suspend fun deleteTask(id: String) = respond { tasks.removeAll { it.id == id }; Unit }
    override suspend fun setTaskStatus(id: String, status: TaskStatus) =
        respond { tasks.replaceAll { if (it.id == id) it.copy(status = status) else it } }
}

class FakeSubjectRepository(val subjects: List<Subject> = emptyList()) : SubjectRepository {
    override suspend fun getSubjects() = Result.success(subjects)
    override suspend fun createSubject(name: String, color: String) = Result.success(Subject("new", name, color))
    override suspend fun updateSubject(id: String, name: String, color: String) = Result.success(Unit)
    override suspend fun deleteSubject(id: String) = Result.success(Unit)
}

class FakeProjectRepository(val projects: List<Project> = emptyList()) : ProjectRepository {
    override suspend fun getProjects() = Result.success(projects)
    override suspend fun getProject(id: String) = Result.success(projects.first { it.id == id })
    override suspend fun createProject(name: String, subjectId: String?, dueAt: Instant?) = Result.success(Unit)
    override suspend fun updateProject(id: String, name: String, subjectId: String?, dueAt: Instant?) =
        Result.success(Unit)
    override suspend fun deleteProject(id: String) = Result.success(Unit)
}

class FakeWorkSessionRepository(val sessions: MutableList<WorkSession> = mutableListOf()) : WorkSessionRepository {
    override suspend fun getPlannedSessions(from: Instant, to: Instant) = Result.success(sessions.toList())
    override suspend fun getSessionsForTask(taskId: String) = Result.success(sessions.filter { it.taskId == taskId })
    override suspend fun planSessions(taskId: String, blocks: List<PlannedBlock>) = Result.success(Unit)
    override suspend fun moveSession(id: String, block: PlannedBlock) = Result.success(Unit)
    override suspend fun deleteSession(id: String) = Result.success(Unit)
    override suspend fun recordCompletedSession(taskId: String, startedAt: Instant, minutes: Int) = Result.success(Unit)
    var historyFailure: AppError? = null
    override suspend fun getAllSessions() =
        historyFailure?.let { Result.failure(it) } ?: Result.success(sessions.toList())
}

class FakeReminderScheduler : com.example.focusflow.domain.ReminderScheduler {
    private var on = true
    override val enabled: Boolean get() = on
    var scheduled: List<com.example.focusflow.domain.Reminder> = emptyList()
    override fun setEnabled(enabled: Boolean) { on = enabled }
    override fun schedule(reminders: List<com.example.focusflow.domain.Reminder>) { scheduled = reminders }
}

class FakeProfileRepository : com.example.focusflow.domain.repository.ProfileRepository {
    override suspend fun getProfile() =
        Result.success(com.example.focusflow.domain.model.UserProfile("ada@example.com", "Ada", 600))
    override suspend fun updateProfile(displayName: String, weeklyGoalMinutes: Int) = Result.success(Unit)
}
