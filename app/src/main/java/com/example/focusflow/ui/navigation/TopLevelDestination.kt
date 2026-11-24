package com.example.focusflow.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.focusflow.R

/** Destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    TODAY(TodayRoute, R.string.nav_today, Icons.Filled.Home),
    CALENDAR(CalendarRoute, R.string.nav_calendar, Icons.Filled.DateRange),
    FOCUS(FocusRoute, R.string.nav_focus, Icons.Filled.PlayArrow),
    STATS(StatsRoute, R.string.nav_stats, Icons.Filled.CheckCircle),
    PROFILE(ProfileRoute, R.string.nav_profile, Icons.Filled.Person),
}
