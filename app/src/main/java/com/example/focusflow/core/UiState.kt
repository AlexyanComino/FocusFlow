package com.example.focusflow.core

/**
 * State exposed by ViewModels to the UI for any screen that loads data.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
