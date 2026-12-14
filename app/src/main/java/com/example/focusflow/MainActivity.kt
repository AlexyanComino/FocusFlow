package com.example.focusflow

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.material3.Surface
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.focusflow.data.Appearance
import com.example.focusflow.data.SettingsStore
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.ui.navigation.FocusFlowApp
import com.example.focusflow.ui.theme.FocusFlowTheme
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.handleDeeplinks
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsStore
    @Inject lateinit var supabase: SupabaseClient
    @Inject lateinit var auth: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity still holds the same intent: its link has already been used.
        if (savedInstanceState == null) handleAuthDeeplink(intent)
        setContent {
            val appearance by settings.appearance.collectAsState()
            val dark = when (appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            // System bar icons must follow the chosen mode, not the system's.
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            FocusFlowTheme(darkTheme = dark) {
                // Gives screens without a Scaffold (onboarding, loading) the theme's colours.
                Surface(Modifier.fillMaxSize()) { FocusFlowApp() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthDeeplink(intent)
    }

    private fun handleAuthDeeplink(intent: Intent?) {
        // Import a session from a confirmation / OTP deep link (focusflow://auth/...).
        // No-op when the activity was opened normally (intent.data is null).
        intent?.let {
            supabase.handleDeeplinks(it, onSessionSuccess = { session ->
                // Called before the session is imported, so the app opens straight on the new password.
                if (session.type == "recovery") auth.setPasswordRecovery(true)
            })
        }
    }
}
