package com.example.focusflow

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.focusflow.data.Appearance
import com.example.focusflow.data.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsStoreTest {
    @Test
    fun settingsSurviveANewInstance() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val first = SettingsStore(context)
        assertEquals(Appearance.SYSTEM, first.appearance.value)
        assertEquals(SettingsStore.DEFAULT_FOCUS_MINUTES, first.focusMinutes.value)

        first.setAppearance(Appearance.DARK)
        first.setFocusMinutes(50)
        val second = SettingsStore(context)
        assertEquals(Appearance.DARK, second.appearance.value)
        assertEquals(50, second.focusMinutes.value)

        context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).edit().clear().commit()
    }
}
