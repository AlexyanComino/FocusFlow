package com.example.focusflow.flows

import javax.inject.Inject
import java.time.Instant
import androidx.compose.ui.test.performScrollTo
import com.example.focusflow.ui.tasks.formatDuration
import com.example.focusflow.fakes.FakeSubjectRepository
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.model.Subject
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.focusflow.R
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.TaskStatus
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CriticalFlowsTest : UiTestBase() {
    @Inject lateinit var subjects: FakeSubjectRepository


    @Test
    fun signUpSignOutAndSignInAgain() {
        launchApp(signedIn = false, onboardingDone = false)

        compose.onNodeWithText(str(R.string.auth_switch_to_register)).performClick()
        compose.onNodeWithText(str(R.string.profile_label_name)).performTextInput("Ada")
        compose.onNodeWithText(str(R.string.profile_label_email)).performTextInput("ada@example.com")
        compose.onNodeWithText(str(R.string.auth_label_password)).performTextInput("secret123")
        compose.onNodeWithText(str(R.string.auth_label_confirm_password)).performTextInput("secret123")
        compose.onNodeWithText(str(R.string.auth_button_register)).performClick()

        waitForText(str(R.string.onboarding_1_title))
        compose.onNodeWithText(str(R.string.onboarding_skip)).performClick()

        waitForText(str(R.string.nav_profile))
        compose.onNodeWithText(str(R.string.nav_profile)).performClick()
        waitForText(str(R.string.profile_logout))
        compose.onNodeWithText(str(R.string.profile_logout)).performClick()
        compose.onNode(hasText(str(R.string.profile_logout)) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()

        waitForText(str(R.string.auth_title_login))
        compose.onNodeWithText(str(R.string.profile_label_email)).performTextInput("ada@example.com")
        compose.onNodeWithText(str(R.string.auth_label_password)).performTextInput("secret123")
        compose.onNodeWithText(str(R.string.auth_button_login)).performClick()

        // Onboarding was completed, so the main screens show directly.
        waitForText(str(R.string.nav_profile))
        compose.onNodeWithText(str(R.string.nav_calendar)).assertIsDisplayed()
    }

    @Test
    fun invalidCredentialsAreRejectedBeforeCallingBackend() {
        launchApp(signedIn = false, onboardingDone = true)
        compose.onNodeWithText(str(R.string.profile_label_email)).performTextInput("not-an-email")
        compose.onNodeWithText(str(R.string.auth_label_password)).performTextInput("secret123")
        compose.onNodeWithText(str(R.string.auth_button_login)).performClick()
        waitForText(str(R.string.auth_error_email))
    }

    @Test
    fun createEditCompleteTask() {
        launchApp(signedIn = true, onboardingDone = true)

        // Empty list guides the user; skip the subject step.
        waitForText(str(R.string.guide_skip_subject))
        compose.onNodeWithText(str(R.string.guide_skip_subject)).performClick()
        compose.onNodeWithText(str(R.string.task_label_title)).performTextInput("Write essay")
        compose.onNodeWithText(str(R.string.profile_action_save)).performClick()
        waitForText("Write essay")

        // Edit
        compose.onNodeWithText("Write essay").performClick()
        waitForText(str(R.string.task_detail_title))
        compose.onNodeWithContentDescription(str(R.string.action_edit)).performClick()
        compose.onNodeWithText(str(R.string.task_label_title)).performTextClearance()
        compose.onNodeWithText(str(R.string.task_label_title)).performTextInput("Write report")
        compose.onNodeWithText(str(R.string.profile_action_save)).performClick()
        waitForText("Write report")
        assertEquals("Write report", tasks.tasks.single().title)

        // Complete from the list: finished tasks leave the "what to do now" view.
        compose.onNodeWithContentDescription(str(R.string.profile_action_back)).performClick()
        waitForText(str(R.string.nav_today))
        // The row is clickable, which merges the checkbox into it: look it up in the unmerged tree.
        compose.onNodeWithContentDescription(str(R.string.task_mark_done, "Write report"), useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(5_000) { tasks.tasks.single().status == TaskStatus.DONE }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Write report").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun deleteTaskFromDetail() {
        tasks.seed("Old homework")
        launchApp(signedIn = true, onboardingDone = true)

        waitForText("Old homework")
        compose.onNodeWithText("Old homework").performClick()
        waitForText(str(R.string.task_detail_title))
        compose.onNodeWithContentDescription(str(R.string.action_delete)).performClick()
        compose.onNodeWithText(str(R.string.action_delete)).performClick()

        waitForText(str(R.string.guide_skip_subject))
        assertTrue(tasks.tasks.isEmpty())
    }

    @Test
    fun startAndStopFocusSession() {
        tasks.seed("Revise chapter 3")
        launchApp(signedIn = true, onboardingDone = true)

        waitForText(str(R.string.nav_focus))
        compose.onNodeWithText(str(R.string.nav_focus)).performClick()
        waitForText(str(R.string.focus_pick_task))
        compose.onNodeWithText(str(R.string.focus_pick_task)).performClick()
        compose.onNodeWithText("Revise chapter 3").performClick()
        compose.onNodeWithText(str(R.string.focus_start)).performClick()

        waitForText(str(R.string.focus_pause))
        compose.onNodeWithText(str(R.string.focus_stop)).performClick()
        waitForText(str(R.string.focus_start))
        // Stopped before a full minute: nothing is recorded.
        assertTrue(sessions.sessions.none { it.status == SessionStatus.COMPLETED })
    }

    @Test
    fun planTaskAndSeeItInCalendar() {
        tasks.seed("Prepare presentation", estimatedMinutes = 90)
        launchApp(signedIn = true, onboardingDone = true)

        waitForText("Prepare presentation")
        compose.onNodeWithText("Prepare presentation").performClick()
        waitForText(str(R.string.planning_add))
        compose.onNodeWithText(str(R.string.planning_add)).performClick()
        compose.onNodeWithText(str(R.string.profile_action_save)).performClick()
        compose.waitUntil(5_000) { sessions.sessions.any { it.status == SessionStatus.PLANNED } }

        compose.onNodeWithContentDescription(str(R.string.profile_action_back)).performClick()
        compose.onNodeWithText(str(R.string.nav_calendar)).performClick()
        waitForText(str(R.string.calendar_today))
        // The default slot is tomorrow, which may fall in next week.
        compose.waitForIdle()
        if (compose.onAllNodesWithText("Prepare presentation").fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithContentDescription(str(R.string.calendar_next_week)).performClick()
        }
        waitForText("Prepare presentation")
    }

    /** Three done Mathematics tasks that took 1.5 times their estimate. */
    private fun seedMathHistory() {
        subjects.subjects += Subject("math", "Mathematics", "#4A90E2")
        repeat(3) {
            val done = tasks.seed("Done $it").copy(subjectId = "math", status = TaskStatus.DONE)
            tasks.tasks.replaceAll { t -> if (t.id == done.id) done else t }
            sessions.sessions += WorkSession("s$it", done.id, SessionStatus.COMPLETED, null, null, Instant.now(), 90)
        }
    }

    @Test
    fun taskFormAppliesTheCorrectedEstimateOnce() {
        seedMathHistory()
        launchApp(signedIn = true, onboardingDone = true)
        compose.onNodeWithContentDescription(str(R.string.task_add)).performClick()
        waitForText(str(R.string.task_label_title))
        compose.onNodeWithText(str(R.string.subjects_title)).performClick()
        compose.onNodeWithText("Mathematics").performClick()
        val hint = str(R.string.estimate_hint, 1.5, "Mathematics")
        waitForText(hint)
        compose.onNodeWithText(str(R.string.estimate_apply, formatDuration(90))).performScrollTo().performClick()
        waitForText("90")
        compose.onNodeWithText(hint).assertDoesNotExist()
    }

    @Test
    fun statsCompareEstimatedAndTrackedTime() {
        seedMathHistory()
        launchApp(signedIn = true, onboardingDone = true)
        compose.onNodeWithText(str(R.string.nav_stats)).performClick()
        waitForText(str(R.string.stats_time_worked))
        val figures = str(R.string.stats_estimate_figures, formatDuration(180), formatDuration(270), 1.5)
        compose.onNode(hasText("Mathematics") and hasText(figures)).performScrollTo().assertExists()
    }

    @Test
    fun statsExplainWhatIsNeededToCompareEstimates() {
        launchApp(signedIn = true, onboardingDone = true)
        compose.onNodeWithText(str(R.string.nav_stats)).performClick()
        waitForText(str(R.string.stats_time_worked))
        compose.onNodeWithText(str(R.string.stats_estimates_empty)).performScrollTo().assertExists()
    }
}
