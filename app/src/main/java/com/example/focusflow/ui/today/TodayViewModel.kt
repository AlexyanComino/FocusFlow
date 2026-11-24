package com.example.focusflow.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.core.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TodayContent(val taskCount: Int)

/**
 * Sample ViewModel showing the project conventions: Hilt injection, a single
 * [UiState] exposed as a [StateFlow], and dispatchers coming from [DispatcherProvider].
 * It will be replaced by the real "What to do now" logic later.
 */
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val dispatchers: DispatcherProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<TodayContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<TodayContent>> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val content = withContext(dispatchers.default) { TodayContent(taskCount = 0) }
            _uiState.value = UiState.Success(content)
        }
    }
}
