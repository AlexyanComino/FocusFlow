package com.example.focusflow.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class ProfileExtras(val bio: String, val avatarIndex: Int, val imageUri: String?)

/**
 * Bio, avatar and photo of each account on this device.
 * shortcut: not synced, move them to `profiles` when they must follow the user to another device.
 */
class ProfileExtrasStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("profile_extras", Context.MODE_PRIVATE)

    fun load(email: String) = ProfileExtras(
        prefs.getString("$email/bio", "").orEmpty(),
        prefs.getInt("$email/avatar", 0),
        prefs.getString("$email/image", null),
    )

    fun save(email: String, extras: ProfileExtras) {
        prefs.edit()
            .putString("$email/bio", extras.bio)
            .putInt("$email/avatar", extras.avatarIndex)
            .putString("$email/image", extras.imageUri)
            .apply()
    }
}
