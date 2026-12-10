package com.example.focusflow.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * Builds the Supabase client used by the whole app.
 *
 * Only the public **anon** key must be used here. It is safe to ship because access to
 * data is enforced by Row Level Security. Never use the `service_role` key in the app.
 */
fun createFocusFlowSupabaseClient(url: String, anonKey: String): SupabaseClient =
    createSupabaseClient(supabaseUrl = url, supabaseKey = anonKey) {
        install(Auth) {
            // Deep link scheme used as the redirect URL for email confirmations,
            // OTP and OAuth. Must match the intent-filter in AndroidManifest.xml
            // and the redirect URL allow-listed in the Supabase dashboard.
            scheme = "focusflow"
            host = "auth"
        }
        install(Postgrest)
    }
