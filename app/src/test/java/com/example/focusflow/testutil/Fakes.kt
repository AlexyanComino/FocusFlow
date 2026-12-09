package com.example.focusflow.testutil

import com.example.focusflow.core.AppError
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.data.auth.AuthStatus
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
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
    override suspend fun signOut() = Result.success(Unit)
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
    override suspend fun setTaskDone(id: String, done: Boolean) = respond { Unit }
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
