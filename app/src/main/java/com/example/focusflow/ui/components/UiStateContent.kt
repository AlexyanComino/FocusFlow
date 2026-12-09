package com.example.focusflow.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.focusflow.R
import com.example.focusflow.core.UiState
import com.example.focusflow.ui.theme.FocusFlowTheme

/** Renders the loading and error states of [state] (with a retry button); [content] gets the data. */
@Composable
fun <T> UiStateContent(
    state: UiState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is UiState.Error -> Column(
            modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }

        is UiState.Success -> Box(modifier) { content(state.data) }
    }
}

/** Centered hint shown when a list has no item. */
@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@PreviewLightDark
@Composable
private fun ErrorStatePreview() = FocusFlowTheme(dynamicColor = false) {
    UiStateContent<Unit>(UiState.Error("Network error. Check your connection and try again."), onRetry = {}) {}
}

@PreviewLightDark
@Composable
private fun LoadingStatePreview() = FocusFlowTheme(dynamicColor = false) {
    UiStateContent<Unit>(UiState.Loading, onRetry = {}) {}
}

@PreviewLightDark
@Composable
private fun EmptyStatePreview() = FocusFlowTheme(dynamicColor = false) {
    EmptyState("No subject yet. Tap + to create one, for example Math or Physics.")
}
