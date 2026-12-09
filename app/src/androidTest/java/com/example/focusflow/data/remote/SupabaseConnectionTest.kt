package com.example.focusflow.data.remote

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.focusflow.BuildConfig
import com.example.focusflow.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

/**
 * Smoke test against the real Supabase project configured in `local.properties`
 * (`project.url` and `project.anonKey`). Needs network access. Skipped when the
 * credentials are the build placeholders.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SupabaseConnectionTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)


    private val client = createFocusFlowSupabaseClient(
        url = BuildConfig.SUPABASE_URL,
        anonKey = BuildConfig.SUPABASE_ANON_KEY,
    )

    // On Android, Auth only finishes initializing once the app reaches the foreground
    // (ProcessLifecycleOwner), so an activity must be running.
    @get:Rule(order = 1)
    val foregroundApp = object : ExternalResource() {
        private var scenario: ActivityScenario<MainActivity>? = null

        override fun before() {
            scenario = ActivityScenario.launch(MainActivity::class.java)
        }

        override fun after() {
            scenario?.close()
        }
    }

    @Before
    fun requireRealCredentials() {
        assumeFalse(
            "Supabase credentials are placeholders; set project.url and project.anonKey in local.properties",
            BuildConfig.SUPABASE_URL.contains("placeholder"),
        )
    }

    @Test
    fun noSessionWhenSignedOut() = runBlockingWithTimeout {
        client.auth.awaitInitialization()
        assertNull(client.auth.currentSessionOrNull())
    }

    @Test
    fun anonymousQueryIsRejectedByRowLevelSecurity() = runBlockingWithTimeout {
        client.auth.awaitInitialization()
        try {
            client.postgrest.from("tasks").select()
            fail("An unauthenticated user must not be able to read tasks")
        } catch (e: RestException) {
            // Reaching the API and being refused proves both connectivity and security.
            assertTrue("Unexpected status ${e.statusCode}", e.statusCode == 401 || e.statusCode == 403)
        }
    }

    @Test
    fun urlPointsToSupabase() {
        assertEquals("https", BuildConfig.SUPABASE_URL.substringBefore("://"))
    }

    private fun runBlockingWithTimeout(block: suspend () -> Unit) = runBlocking {
        withTimeout(30_000) { block() }
    }
}
