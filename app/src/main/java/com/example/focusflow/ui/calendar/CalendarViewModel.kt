package com.example.focusflow.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.CalendarItem
import com.example.focusflow.domain.buildWeekItems
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarContent(
    val weekStart: LocalDate,
    val items: List<CalendarItem>,
    val subjects: List<Subject>,
    val today: LocalDate,
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val sessions: WorkSessionRepository,
    private val subjects: SubjectRepository,
    private val clock: Clock,
) : ViewModel() {

    private var weekStart = startOfWeek(LocalDate.now(clock))

    private val _uiState = MutableStateFlow<UiState<CalendarContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<CalendarContent>> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val start = weekStart
        viewModelScope.launch {
            val zone = clock.zone
            _uiState.value = runCatching {
                val allTasks = tasks.getTasks().getOrThrow()
                val planned = sessions.getPlannedSessions(
                    start.atStartOfDay(zone).toInstant(),
                    start.plusDays(7).atStartOfDay(zone).toInstant(),
                ).getOrThrow()
                CalendarContent(
                    start, buildWeekItems(start, allTasks, planned, zone),
                    subjects.getSubjects().getOrThrow(), LocalDate.now(clock),
                )
            }.fold(
                onSuccess = { UiState.Success(it) },
                // A failed refresh keeps the week on screen, but never passes it off as another week.
                onFailure = { error ->
                    (_uiState.value as? UiState.Success)?.takeIf { it.data.weekStart == start }
                        ?: UiState.Error(error.message.orEmpty())
                },
            )
        }
    }

    fun previousWeek() = goTo(weekStart.minusWeeks(1))
    fun nextWeek() = goTo(weekStart.plusWeeks(1))
    fun today() = goTo(startOfWeek(LocalDate.now(clock)))

    private fun goTo(start: LocalDate) {
        weekStart = start
        load()
    }

    // shortcut: weeks start on Monday, use the locale's first day of week if needed.
    private fun startOfWeek(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
