package com.example.focusflow.flows

import androidx.test.runner.lifecycle.Stage
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.onNodeWithContentDescription
import com.example.focusflow.domain.model.TaskStatus
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.runBlocking
import com.example.focusflow.data.ProfileExtrasStore
import com.example.focusflow.data.ProfileExtras
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.focusflow.R
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** One test per bug found in review, so it cannot come back. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RegressionTest : UiTestBase() {

    private fun tab(label: Int) {
        compose.onNodeWithText(str(label)).performClick()
        compose.waitForIdle()
    }

    private fun waitForTasksStat(count: String) = compose.waitUntil(5_000) {
        compose.onAllNodes(hasText(count) and hasText(str(R.string.profile_stat_tasks))).fetchSemanticsNodes().isNotEmpty()
    }

    private fun openApp() {
        launchApp(signedIn = true, onboardingDone = true)
        waitForText(str(R.string.nav_profile))
    }

    @Test
    fun changePasswordReallyChangesIt() {
        openApp()
        tab(R.string.nav_profile)
        waitForText(str(R.string.profile_edit))
        compose.onNodeWithText(str(R.string.profile_edit)).performClick()
        waitForText(str(R.string.profile_edit_change_password))
        compose.onNodeWithText(str(R.string.profile_edit_change_password)).performScrollTo().performClick()
        compose.onNodeWithText(str(R.string.password_new)).performTextInput("newsecret")
        compose.onNodeWithText(str(R.string.auth_label_confirm_password)).performTextInput("newsecret")
        compose.onNodeWithText(str(R.string.password_new)).assertExists()
        compose.onAllNodesWithText(str(R.string.profile_action_save)).onLast().performClick()
        compose.waitForIdle()
        assertEquals("newsecret", auth.newPassword)
    }

    @Test
    fun bioSurvivesARestart() {
        ProfileExtrasStore(context).save("test@focusflow.app", ProfileExtras("Third year, physics", 1, null))
        openApp()
        tab(R.string.nav_profile)
        waitForText("Third year, physics")
    }

    @Test
    fun profileNumbersRefreshWhenTheTabReopens() {
        val task = tasks.seed("Done one")
        openApp()
        tab(R.string.nav_profile)
        waitForTasksStat("0")
        tab(R.string.nav_today)
        runBlocking { tasks.setTaskStatus(task.id, TaskStatus.DONE) }
        tab(R.string.nav_profile)
        waitForTasksStat("1")
    }

    @Test
    fun focusListShowsTasksAddedAfterTheFirstVisit() {
        tasks.seed("Old task")
        openApp()
        tab(R.string.nav_focus)
        tab(R.string.nav_today)
        tasks.seed("Brand new task")
        tab(R.string.nav_focus)
        compose.onNodeWithText(str(R.string.focus_pick_task)).performClick()
        waitForText("Brand new task")
    }

    @Test
    fun focusMinutesCanBeClearedAndRetyped() {
        openApp()
        tab(R.string.nav_focus)
        waitForText(str(R.string.focus_work_minutes))
        compose.onNodeWithText(str(R.string.focus_work_minutes)).performScrollTo().performTextReplacement("")
        compose.onNodeWithText(str(R.string.focus_work_minutes)).performTextInput("50")
        waitForText("50:00")
        compose.onNodeWithText(str(R.string.focus_work_minutes)).performTextReplacement("25")
    }

    @Test
    fun signingOutStopsTheTimer() {
        tasks.seed("Read")
        openApp()
        tab(R.string.nav_focus)
        compose.onNodeWithText(str(R.string.focus_pick_task)).performClick()
        compose.onNodeWithText("Read").performClick()
        compose.onNodeWithText(str(R.string.focus_start)).performClick()
        waitForText(str(R.string.focus_pause))
        tab(R.string.nav_profile)
        waitForText(str(R.string.profile_logout))
        compose.onNodeWithText(str(R.string.profile_logout)).performScrollTo().performClick()
        compose.onNode(hasText(str(R.string.profile_logout)) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        waitForText(str(R.string.auth_title_login))
        auth.signInDirectly()
        waitForText(str(R.string.nav_focus))
        tab(R.string.nav_focus)
        waitForText(str(R.string.focus_start))
    }

    @Test
    fun taskCanBeMarkedInProgress() {
        tasks.seed("Essay")
        openApp()
        waitForText("Essay")
        compose.onNodeWithText("Essay").performClick()
        waitForText(str(R.string.status_in_progress))
        compose.onNodeWithText(str(R.string.status_in_progress)).performClick()
        compose.waitUntil(5_000) { tasks.tasks.single().status == TaskStatus.IN_PROGRESS }
    }

    @Test
    fun taskFormSurvivesARecreation() {
        openApp()
        compose.onNodeWithContentDescription(str(R.string.task_add)).performClick()
        waitForText(str(R.string.task_label_title))
        compose.onNodeWithText(str(R.string.task_label_title)).performTextInput("Typed title")
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).first().recreate()
        }
        waitForText("Typed title")
    }

    @Test
    fun theFirstTaskSaysWhyItIsFirst() {
        tasks.seed("Essay")
        openApp()
        waitForText("Do this first: no deadline, 1 h of work, medium priority")
    }
}
