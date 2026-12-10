package com.example.focusflow.flows

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.focusflow.BuildConfig
import com.example.focusflow.MainActivity
import com.example.focusflow.core.AppError
import com.example.focusflow.core.DefaultDispatcherProvider
import com.example.focusflow.data.profile.ProfileRepositoryImpl
import com.example.focusflow.data.project.ProjectRepositoryImpl
import com.example.focusflow.data.session.WorkSessionRepositoryImpl
import com.example.focusflow.data.subject.SubjectRepositoryImpl
import com.example.focusflow.data.task.TaskRepositoryImpl
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end check of the real repositories against the real Supabase project, with two throwaway
 * accounts. It writes data, so it only runs when started with
 * `-Pandroid.testInstrumentationRunnerArguments.realBackend=true`. Test accounts are named
 * `focusflow-it-a@example.com` and `-b@` (created in the database beforehand, password passed as
 * `-Pandroid.testInstrumentationRunnerArguments.itPassword=...`); remove them with
 * `delete from auth.users where email like 'focusflow-it-%'` (cascades to all their rows).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RealBackendTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)

    private var scenario: ActivityScenario<MainActivity>? = null

    @After fun close() { scenario?.close() }

    private class Account(val client: SupabaseClient) {
        val dispatchers = DefaultDispatcherProvider()
        val profile = ProfileRepositoryImpl(client.auth, client.postgrest, dispatchers)
        val subjects = SubjectRepositoryImpl(client.postgrest, dispatchers)
        val projects = ProjectRepositoryImpl(client.postgrest, dispatchers)
        val tasks = TaskRepositoryImpl(client.postgrest, dispatchers)
        val sessions = WorkSessionRepositoryImpl(client.postgrest, dispatchers)
    }

    // Each client keeps its session in memory so the two accounts never share stored credentials.
    private suspend fun signIn(prefix: String): Account {
        val client = createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) {
            install(Auth) {
                sessionManager = MemorySessionManager()
                autoLoadFromStorage = false
                autoSaveToStorage = false
            }
            install(Postgrest)
        }
        client.auth.awaitInitialization()
        client.auth.signInWith(Email) {
            email = "focusflow-it-$prefix@example.com"
            password = InstrumentationRegistry.getArguments().getString("itPassword").orEmpty()
        }
        assertNotNull(client.auth.currentSessionOrNull())
        return Account(client)
    }

    private fun <T> Result<T>.ok(what: String): T =
        getOrElse { fail("$what failed: ${it.message}"); throw it }

    private fun input(title: String, subjectId: String?, projectId: String?, due: Instant?) = TaskInput(
        title, "notes", TaskType.EXAM, subjectId, projectId, due, Priority.HIGH, 90,
    )

    @Test
    fun fullFlowAndRowLevelIsolation() = runBlocking {
        assumeTrue(
            "Opt-in: pass -Pandroid.testInstrumentationRunnerArguments.realBackend=true",
            InstrumentationRegistry.getArguments().getString("realBackend") == "true",
        )
        assumeTrue("Placeholder credentials", !BuildConfig.SUPABASE_URL.contains("placeholder"))
        // Supabase Auth only finishes initialising while the app is in the foreground.
        scenario = ActivityScenario.launch(MainActivity::class.java)

        withTimeout(120_000) {
            val a = signIn("a")
            val b = signIn("b")

            // Profile: created by the sign-up trigger, with the default goal.
            assertEquals(600, a.profile.getProfile().ok("profile load").weeklyGoalMinutes)
            a.profile.updateProfile("  Alice  ", 300).ok("profile update")
            a.profile.getProfile().ok("profile reload").let {
                assertEquals("Alice", it.displayName)
                assertEquals(300, it.weeklyGoalMinutes)
            }

            // Subjects
            val math = a.subjects.createSubject("Math", "#4A90E2").ok("create subject")
            assertTrue(a.subjects.createSubject("math", "#D0021B").exceptionOrNull() is AppError.Validation) // unique, case-insensitive
            assertTrue(a.subjects.createSubject("   ", "#D0021B").exceptionOrNull() is AppError.Validation)
            a.subjects.updateSubject(math.id, "Mathematics", "#7ED321").ok("update subject")
            assertEquals("Mathematics", a.subjects.getSubjects().ok("list subjects").single().name)

            // Projects
            a.projects.createProject("Thesis", math.id, null).ok("create project")
            val project = a.projects.getProjects().ok("list projects").single()
            assertEquals(math.id, project.subjectId)

            // Tasks: every field round-trips
            val due = Instant.now().plus(5, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS)
            a.tasks.createTask(input("Exam prep", math.id, project.id, due)).ok("create task")
            val task = a.tasks.getTasks().ok("list tasks").single()
            assertEquals(input("Exam prep", math.id, project.id, due), TaskInput(
                task.title, task.notes, task.type, task.subjectId, task.projectId, task.dueAt, task.priority, task.estimatedMinutes,
            ))
            assertEquals(1, a.tasks.getTasks(project.id).ok("tasks of project").size)
            assertTrue(a.tasks.createTask(input("", null, null, null)).exceptionOrNull() is AppError.Validation)

            // Editing can clear optional fields
            a.tasks.updateTask(task.id, input("Exam prep v2", null, null, null)).ok("update task")
            a.tasks.getTask(task.id).ok("reload task").let {
                assertEquals("Exam prep v2", it.title)
                assertNull(it.subjectId); assertNull(it.projectId); assertNull(it.dueAt)
            }

            // Completion is tracked by the database trigger
            a.tasks.setTaskStatus(task.id, TaskStatus.DONE).ok("complete")
            a.tasks.getTask(task.id).ok("after complete").let {
                assertEquals(TaskStatus.DONE, it.status); assertNotNull(it.completedAt)
            }
            a.tasks.setTaskStatus(task.id, TaskStatus.TODO).ok("uncomplete")
            assertNull(a.tasks.getTask(task.id).ok("after uncomplete").completedAt)

            // Sessions
            val start = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS)
            a.sessions.planSessions(task.id, listOf(PlannedBlock(start, 45), PlannedBlock(start.plusSeconds(7200), 45))).ok("plan")
            val planned = a.sessions.getPlannedSessions(start.minusSeconds(60), start.plusSeconds(86_400)).ok("planned range")
            assertEquals(2, planned.size)
            assertEquals(start, planned.first().plannedStart)
            a.sessions.moveSession(planned.first().id, PlannedBlock(start.plusSeconds(3600), 30)).ok("move")
            assertTrue(a.sessions.getSessionsForTask(task.id).ok("for task").any { it.plannedMinutes == 30 })
            a.sessions.deleteSession(planned.last().id).ok("delete session")
            a.sessions.recordCompletedSession(task.id, Instant.now().truncatedTo(ChronoUnit.SECONDS), 25).ok("record")
            a.sessions.getAllSessions().ok("all sessions").let { all ->
                assertEquals(1, all.count { it.status == SessionStatus.PLANNED })
                assertEquals(25, all.single { it.status == SessionStatus.COMPLETED }.actualMinutes)
            }

            // Deleting a subject keeps its tasks, unassigned
            a.tasks.updateTask(task.id, input("Exam prep v2", math.id, null, null)).ok("assign subject")
            a.subjects.deleteSubject(math.id).ok("delete subject")
            assertNull(a.tasks.getTask(task.id).ok("after subject delete").subjectId)

            // ---- Row Level Security: account B sees and changes nothing of A ----
            assertTrue(b.tasks.getTasks().ok("B tasks").isEmpty())
            assertTrue(b.projects.getProjects().ok("B projects").isEmpty())
            assertTrue(b.sessions.getAllSessions().ok("B sessions").isEmpty())
            assertNotNull("B must not read A's task", b.tasks.getTask(task.id).exceptionOrNull())
            b.tasks.updateTask(task.id, input("hacked", null, null, null))
            b.tasks.deleteTask(task.id)
            b.tasks.setTaskStatus(task.id, TaskStatus.DONE)
            a.tasks.getTask(task.id).ok("A's task survives B").let {
                assertEquals("Exam prep v2", it.title); assertEquals(TaskStatus.TODO, it.status)
            }
            // B cannot attach its data to A's subject/project
            val bSubject = b.subjects.createSubject("Biology", "#BD10E0").ok("B subject")
            a.projects.createProject("Second", null, null).ok("A second project")
            val aProject = a.projects.getProjects().ok("A projects").first { it.name == "Second" }
            assertNotNull("B must not use A's project", b.tasks.createTask(input("x", bSubject.id, aProject.id, null)).exceptionOrNull())
            assertNotNull("B must not plan sessions on A's task", b.sessions.planSessions(task.id, listOf(PlannedBlock(start, 30))).exceptionOrNull())
            assertEquals(1, a.sessions.getAllSessions().ok("A sessions untouched").count { it.status == SessionStatus.PLANNED })

            // Cleanup of A's rows (the accounts themselves are removed with the CLI)
            a.tasks.deleteTask(task.id).ok("delete task")
            assertTrue(a.sessions.getAllSessions().ok("cascade").isEmpty()) // sessions go with the task
            a.projects.getProjects().ok("list").forEach { a.projects.deleteProject(it.id).ok("delete project") }
            b.subjects.deleteSubject(bSubject.id).ok("B cleanup")
        }
    }
}
