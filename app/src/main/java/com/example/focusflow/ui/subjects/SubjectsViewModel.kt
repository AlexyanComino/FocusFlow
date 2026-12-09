package com.example.focusflow.ui.subjects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.repository.SubjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@HiltViewModel
class SubjectsViewModel @Inject constructor(
    private val repository: SubjectRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Subject>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Subject>>> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    /** One-shot error messages for a snackbar. */
    val messages = _messages.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            repository.getSubjects()
                .onSuccess { _uiState.value = UiState.Success(it) }
                .onFailure { _uiState.value = UiState.Error(it.message.orEmpty()) }
        }
    }

    /** Creates a subject, or updates it when [id] is not null. [onSuccess] runs once saved. */
    fun save(id: String?, name: String, color: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = if (id == null) {
                repository.createSubject(name, color).map { }
            } else {
                repository.updateSubject(id, name, color)
            }
            afterWrite(result, onSuccess)
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { afterWrite(repository.deleteSubject(id)) }
    }

    private suspend fun afterWrite(result: Result<Unit>, onSuccess: () -> Unit = {}) {
        result
            .onSuccess {
                onSuccess()
                load()
            }
            .onFailure { _messages.send(it.message.orEmpty()) }
    }
}
