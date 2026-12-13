package com.example.focusflow.flows

import android.graphics.Bitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.focusflow.R
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.fakes.FakeProjectRepository
import com.example.focusflow.fakes.FakeSubjectRepository
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Takes the README/docs screenshots from seeded in-memory data. Opt-in:
 * `-Pandroid.testInstrumentationRunnerArguments.screenshots=true`; images land in the app's external
 * files dir under `screenshots/` (pull them with adb).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ScreenshotsTest : UiTestBase() {
    @Inject lateinit var subjects: FakeSubjectRepository
    @Inject lateinit var projects: FakeProjectRepository

    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val zone = ZoneId.systemDefault()
    private val dir get() = File(context.getExternalFilesDir(null), "screenshots").apply { mkdirs() }

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(600)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun at(daysFromToday: Long, hour: Int, minute: Int = 0): Instant =
        LocalDate.now(zone).plusDays(daysFromToday).atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()

    private fun task(title: String, subject: Subject?, project: Project?, due: Instant?, priority: Priority, minutes: Int,
                     status: TaskStatus = TaskStatus.TODO, type: TaskType = TaskType.ASSIGNMENT): Task =
        Task(UUID.randomUUID().toString(), title, "", type, subject?.id, project?.id, due, priority, minutes, status,
            if (status == TaskStatus.DONE) Instant.now() else null).also { tasks.tasks += it }

    private fun seed(): Task {
        val math = Subject("s1", "Mathematics", "#4A90E2").also { subjects.subjects += it }
        val physics = Subject("s2", "Physics", "#D0021B").also { subjects.subjects += it }
        val lit = Subject("s3", "Literature", "#7ED321").also { subjects.subjects += it }
        val thesis = Project("p1", "Physics lab report", physics.id, at(6, 18)).also { projects.projects += it }
        projects.projects += Project("p2", "Reading list", lit.id, null)

        val exam = task("Calculus midterm exam", math, null, at(2, 9), Priority.HIGH, 240, type = TaskType.EXAM)
        task("Problem set 7", math, null, at(-1, 23, 59), Priority.MEDIUM, 90)
        task("Lab report: pendulum", physics, thesis, at(0, 20), Priority.HIGH, 120, type = TaskType.PROJECT)
        task("Read chapters 4 to 6", lit, null, at(4, 12), Priority.LOW, 150)
        task("Essay outline", lit, null, at(5, 10), Priority.MEDIUM, 60)
        task("Quantum worksheet", physics, thesis, at(-3, 10), Priority.LOW, 45, status = TaskStatus.DONE)
        task("Linear algebra homework", math, null, at(-5, 10), Priority.MEDIUM, 60, status = TaskStatus.DONE)

        fun planned(t: Task, start: Instant, minutes: Int) =
            sessions.sessions.add(WorkSession(UUID.randomUUID().toString(), t.id, SessionStatus.PLANNED, start, minutes, null, null))
        planned(exam, at(0, 10), 90); planned(exam, at(1, 14), 90)
        // Time worked this week, for the statistics
        val monday = LocalDate.now(zone).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
        listOf(0 to 50, 1 to 75, 2 to 25, 3 to 100).forEach { (offset, minutes) ->
            val day = monday.plusDays(offset.toLong())
            if (!day.isAfter(LocalDate.now(zone))) {
                sessions.sessions.add(WorkSession(UUID.randomUUID().toString(), exam.id, SessionStatus.COMPLETED, null, null,
                    day.atTime(15, 0).atZone(zone).toInstant().truncatedTo(ChronoUnit.SECONDS), minutes))
            }
        }
        // Finished and timed in earlier weeks, for the estimate comparison
        listOf("Trigonometry sheet" to 75, "Probability quiz prep" to 90, "Vectors exercises" to 85)
            .forEachIndexed { i, (title, minutes) ->
                val done = task(title, math, null, at(-14L - i, 10), Priority.LOW, 60, status = TaskStatus.DONE)
                tasks.tasks[tasks.tasks.lastIndex] = done.copy(completedAt = at(-14L - i, 16))
                sessions.sessions.add(WorkSession(UUID.randomUUID().toString(), done.id, SessionStatus.COMPLETED,
                    null, null, at(-14L - i, 15), minutes))
            }
        return exam
    }

    @Test
    fun takeScreenshots() {
        assumeTrue("Opt-in: pass -Pandroid.testInstrumentationRunnerArguments.screenshots=true",
            InstrumentationRegistry.getArguments().getString("screenshots") == "true")
        val exam = seed()

        launchApp(signedIn = false, onboardingDone = false)
        waitForText(str(R.string.auth_title_login))
        shot("01-login")
        auth.signInDirectly()
        waitForText(str(R.string.onboarding_1_title))
        shot("02-onboarding")
        compose.onNodeWithText(str(R.string.onboarding_skip)).performClick()

        waitForText("Calculus midterm exam")
        shot("03-today")
        compose.onNodeWithText("Calculus midterm exam").performClick()
        waitForText(str(R.string.planning_add))
        shot("04-task-detail")
        compose.onNodeWithContentDescription(str(R.string.profile_action_back)).performClick()

        compose.onNodeWithContentDescription(str(R.string.task_add)).performClick()
        waitForText(str(R.string.task_label_title))
        shot("05-task-form")
        compose.onNodeWithContentDescription(str(R.string.profile_action_back)).performClick()

        waitForText(str(R.string.subjects_title))
        compose.onNode(hasText(str(R.string.subjects_title)) and isButton).performClick()
        waitForText("Mathematics")
        shot("06-subjects")
        compose.onNodeWithContentDescription(str(R.string.profile_action_back)).performClick()
        waitForText(str(R.string.projects_title))
        compose.onNode(hasText(str(R.string.projects_title)) and isButton).performClick()
        waitForText("Physics lab report")
        shot("07-projects")
        compose.onNodeWithContentDescription(str(R.string.profile_action_back)).performClick()

        compose.onNodeWithText(str(R.string.nav_calendar)).performClick()
        waitForText(str(R.string.calendar_today))
        shot("08-calendar")

        compose.onNodeWithText(str(R.string.nav_focus)).performClick()
        waitForText(str(R.string.focus_pick_task))
        compose.onNodeWithText(str(R.string.focus_pick_task)).performClick()
        compose.onNodeWithText(exam.title).performClick()
        shot("09-focus")
        compose.onNodeWithText(str(R.string.focus_start)).performClick()
        waitForText(str(R.string.focus_pause))
        shot("10-focus-running")
        compose.onNodeWithText(str(R.string.focus_stop)).performClick()

        compose.onNodeWithText(str(R.string.nav_stats)).performClick()
        waitForText(str(R.string.stats_time_worked))
        compose.onNodeWithText(str(R.string.stats_chart_projects)).performScrollTo()
        shot("11-stats")

        compose.onNodeWithText(str(R.string.nav_profile)).performClick()
        waitForText(str(R.string.profile_logout))
        shot("12-profile")
    }
}
