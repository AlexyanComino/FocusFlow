package com.example.focusflow.ui.focus

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.focusflow.R
import com.example.focusflow.ui.components.PlaceholderScreen

@Composable
fun FocusScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(title = stringResource(R.string.nav_focus), modifier = modifier)
}
