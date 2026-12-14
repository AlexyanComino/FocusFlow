package com.example.focusflow.fakes

import com.example.focusflow.core.AppError
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.data.auth.AuthStatus
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.domain.model.UserProfile
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.repository.ProfileRepository
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory backend used by the UI tests instead of Supabase. One instance per test. */

@Singleton
class FakeAuthRepository @Inject constructor() : AuthRepository {
    private val _status = MutableStateFlow<AuthStatus>(AuthStatus.Unauthenticated)
    override val authStatus: StateFlow<AuthStatus> = _status.asStateFlow()

    fun signInDirectly() { _status.value = AuthStatus.Authenticated("test@focusflow.app", "Test") }

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        _status.value = AuthStatus.Authenticated(email, "Test")
        return Result.success(Unit)
    }

    override suspend fun signUp(email: String, password: String, name: String): Result<Unit> {
        _status.value = AuthStatus.Authenticated(email, name)
        return Result.success(Unit)
    }

    override suspend fun signInWithGoogle(): Result<Unit> {
        _status.value = AuthStatus.Authenticated("test@focusflow.app", "Test")
        return Result.success(Unit)
    }

    var newPassword: String? = null
    override suspend fun changePassword(newPassword: String): Result<Unit> {
        this.newPassword = newPassword
        return Result.success(Unit)
    }

    override suspend fun sendPasswordReset(email: String) = Result.success(Unit)

    private val _recovery = MutableStateFlow(false)
    override val passwordRecovery: StateFlow<Boolean> = _recovery.asStateFlow()
    override fun setPasswordRecovery(active: Boolean) { _recovery.value = active }

    override suspend fun signOut(): Result<Unit> {
        _status.value = AuthStatus.Unauthenticated
        return Result.success(Unit)
    }
}

@Singleton
class FakeProfileRepository @Inject constructor() : ProfileRepository {
    private var profile = UserProfile("test@focusflow.app", "Test", 600)
    override suspend fun getProfile() = Result.success(profile)
    override suspend fun updateProfile(displayName: String, weeklyGoalMinutes: Int): Result<Unit> {
        profile = profile.copy(displayName = displayName, weeklyGoalMinutes = weeklyGoalMinutes)
        return Result.success(Unit)
    }
}

@Singleton
class FakeSubjectRepository @Inject constructor() : SubjectRepository {
    val subjects = CopyOnWriteArrayList<Subject>()
    override suspend fun getSubjects() = Result.success(subjects.toList())
    override suspend fun createSubject(name: String, color: String): Result<Subject> {
        if (name.isBlank()) return Result.failure(AppError.Validation("Name is required."))
        return Result.success(Subject(UUID.randomUUID().toString(), name.trim(), color).also { subjects += it })
    }
    override suspend fun updateSubject(id: String, name: String, color: String): Result<Unit> {
        subjects.replaceAll { if (it.id == id) it.copy(name = name, color = color) else it }
        return Result.success(Unit)
    }
    override suspend fun deleteSubject(id: String): Result<Unit> {
        subjects.removeAll { it.id == id }
        return Result.success(Unit)
    }
}

@Singleton
class FakeProjectRepository @Inject constructor() : ProjectRepository {
    val projects = CopyOnWriteArrayList<Project>()
    override suspend fun getProjects() = Result.success(projects.toList())
    override suspend fun getProject(id: String) = projects.firstOrNull { it.id == id }
        ?.let { Result.success(it) } ?: Result.failure(AppError.Unknown())
    override suspend fun createProject(name: String, subjectId: String?, dueAt: Instant?): Result<Unit> {
        projects += Project(UUID.randomUUID().toString(), name.trim(), subjectId, dueAt)
        return Result.success(Unit)
    }
    override suspend fun updateProject(id: String, name: String, subjectId: String?, dueAt: Instant?): Result<Unit> {
        projects.replaceAll { if (it.id == id) it.copy(name = name, subjectId = subjectId, dueAt = dueAt) else it }
        return Result.success(Unit)
    }
    override suspend fun deleteProject(id: String): Result<Unit> {
        projects.removeAll { it.id == id }
        return Result.success(Unit)
    }
}

@Singleton
class FakeTaskRepository @Inject constructor() : TaskRepository {
    val tasks = CopyOnWriteArrayList<Task>()

    fun seed(title: String, estimatedMinutes: Int = 60): Task =
        Task(
            UUID.randomUUID().toString(), title, "", TaskType.ASSIGNMENT, null, null, null,
            Priority.MEDIUM, estimatedMinutes, TaskStatus.TODO, null,
        ).also { tasks += it }

    override suspend fun getTasks(projectId: String?) =
        Result.success(tasks.filter { projectId == null || it.projectId == projectId })

    override suspend fun getTask(id: String) = tasks.firstOrNull { it.id == id }
        ?.let { Result.success(it) } ?: Result.failure(AppError.Unknown())

    override suspend fun createTask(input: TaskInput): Result<Unit> {
        if (input.title.isBlank()) return Result.failure(AppError.Validation("Title is required."))
        tasks += Task(
            UUID.randomUUID().toString(), input.title.trim(), input.notes, input.type, input.subjectId,
            input.projectId, input.dueAt, input.priority, input.estimatedMinutes, TaskStatus.TODO, null,
        )
        return Result.success(Unit)
    }

    override suspend fun updateTask(id: String, input: TaskInput): Result<Unit> {
        tasks.replaceAll {
            if (it.id != id) it else it.copy(
                title = input.title.trim(), notes = input.notes, type = input.type, subjectId = input.subjectId,
                projectId = input.projectId, dueAt = input.dueAt, priority = input.priority,
                estimatedMinutes = input.estimatedMinutes,
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTask(id: String): Result<Unit> {
        tasks.removeAll { it.id == id }
        return Result.success(Unit)
    }

    override suspend fun setTaskStatus(id: String, status: TaskStatus): Result<Unit> {
        tasks.replaceAll { if (it.id == id) it.copy(status = status) else it }
        return Result.success(Unit)
    }
}

@Singleton
class FakeWorkSessionRepository @Inject constructor() : WorkSessionRepository {
    val sessions = CopyOnWriteArrayList<WorkSession>()

    override suspend fun getPlannedSessions(from: Instant, to: Instant) = Result.success(
        sessions.filter { it.status == SessionStatus.PLANNED && it.plannedStart!! >= from && it.plannedStart < to },
    )
    override suspend fun getSessionsForTask(taskId: String) = Result.success(sessions.filter { it.taskId == taskId })
    override suspend fun planSessions(taskId: String, blocks: List<PlannedBlock>): Result<Unit> {
        blocks.forEach {
            sessions += WorkSession(UUID.randomUUID().toString(), taskId, SessionStatus.PLANNED, it.start, it.minutes, null, null)
        }
        return Result.success(Unit)
    }
    override suspend fun moveSession(id: String, block: PlannedBlock): Result<Unit> {
        sessions.replaceAll { if (it.id == id) it.copy(plannedStart = block.start, plannedMinutes = block.minutes) else it }
        return Result.success(Unit)
    }
    override suspend fun deleteSession(id: String): Result<Unit> {
        sessions.removeAll { it.id == id }
        return Result.success(Unit)
    }
    override suspend fun recordCompletedSession(taskId: String, startedAt: Instant, minutes: Int): Result<Unit> {
        sessions += WorkSession(UUID.randomUUID().toString(), taskId, SessionStatus.COMPLETED, null, null, startedAt, minutes)
        return Result.success(Unit)
    }
    override suspend fun getAllSessions() = Result.success(sessions.toList())
}
