package com.example.focusflow.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Appearance { SYSTEM, LIGHT, DARK }

/** Device-local preferences: the colour mode and the length of a focus session. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _appearance = MutableStateFlow(
        Appearance.entries.firstOrNull { it.name == prefs.getString(KEY_APPEARANCE, null) } ?: Appearance.SYSTEM,
    )
    val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

    private val _focusMinutes = MutableStateFlow(prefs.getInt(KEY_FOCUS, DEFAULT_FOCUS_MINUTES))
    val focusMinutes: StateFlow<Int> = _focusMinutes.asStateFlow()

    fun setAppearance(value: Appearance) {
        prefs.edit().putString(KEY_APPEARANCE, value.name).apply()
        _appearance.value = value
    }

    fun setFocusMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_FOCUS, minutes).apply()
        _focusMinutes.value = minutes
    }

    companion object {
        const val DEFAULT_FOCUS_MINUTES = 25
        private const val KEY_APPEARANCE = "appearance"
        private const val KEY_FOCUS = "focus_minutes"
    }
}
