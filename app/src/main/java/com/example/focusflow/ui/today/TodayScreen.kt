package com.example.focusflow.ui.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.core.UiState
import com.example.focusflow.ui.components.PlaceholderScreen

@Composable
fun TodayScreen(
    onOpenSubjects: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is UiState.Error -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(state.message)
        }

        is UiState.Success -> Box(modifier.fillMaxSize()) {
            PlaceholderScreen(title = stringResource(R.string.nav_today))
            Button(onClick = onOpenSubjects, modifier = Modifier.align(Alignment.BottomCenter)) {
                Text(stringResource(R.string.subjects_title))
            }
        }
    }
}
