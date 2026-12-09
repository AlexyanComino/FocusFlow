package com.example.focusflow.data

import androidx.annotation.StringRes
import com.example.focusflow.R

val Appearance.labelRes: Int
    @StringRes get() = when (this) {
        Appearance.SYSTEM -> R.string.appearance_system
        Appearance.LIGHT -> R.string.appearance_light
        Appearance.DARK -> R.string.appearance_dark
    }
