package com.example.focusflow.flows

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.example.focusflow.MainActivity
import com.example.focusflow.fakes.FakeAuthRepository
import com.example.focusflow.fakes.FakeTaskRepository
import com.example.focusflow.fakes.FakeWorkSessionRepository
import dagger.hilt.android.testing.HiltAndroidRule
import javax.inject.Inject
import org.junit.After
import org.junit.Before
import org.junit.Rule

/**
 * Starts the real MainActivity on in-memory fakes. The app is launched by [launchApp] (not by a rule)
 * so that the on-device onboarding flag can be set first.
 */
abstract class UiTestBase {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val permission: GrantPermissionRule =
        if (Build.VERSION.SDK_INT >= 33) GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
        else GrantPermissionRule.grant()
    @get:Rule(order = 2) val compose = createEmptyComposeRule()

    @Inject lateinit var auth: FakeAuthRepository
    @Inject lateinit var tasks: FakeTaskRepository
    @Inject lateinit var sessions: FakeWorkSessionRepository

    private var scenario: ActivityScenario<MainActivity>? = null
    protected val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun injectFakes() = hilt.inject()

    @After fun closeApp() {
        scenario?.close()
    }

    protected fun str(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    protected fun launchApp(signedIn: Boolean, onboardingDone: Boolean) {
        context.getSharedPreferences("onboarding", Context.MODE_PRIVATE).edit().putBoolean("done", onboardingDone).commit()
        context.getSharedPreferences("focus_pending", Context.MODE_PRIVATE).edit().clear().commit()
        if (signedIn) auth.signInDirectly()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    protected fun waitForText(text: String, timeoutMs: Long = 5_000) {
        compose.waitUntil(timeoutMs) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
