package com.example.focusflow.ui.stats

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.EstimateAccuracy
import com.example.focusflow.domain.Stats
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.tasks.formatDuration
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    Scaffold(modifier = modifier, topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_stats)) }) }) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { content ->
            val stats = content.stats
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatCard(R.string.stats_time_worked) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Figure(R.string.stats_today, formatDuration(stats.todayMinutes))
                        Figure(R.string.stats_week, formatDuration(stats.weekMinutes))
                        Figure(R.string.stats_total, formatDuration(stats.totalMinutes))
                    }
                }
                StatCard(R.string.stats_tasks_completed) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Figure(R.string.stats_week, stats.completedThisWeek.toString())
                        Figure(R.string.stats_total, stats.completedTotal.toString())
                        Figure(R.string.stats_completion_rate, "${(stats.completionRate * 100).roundToInt()}%")
                    }
                }
                GoalCard(stats)
                StatCard(R.string.stats_chart_week) { WeekBarChart(stats.dailyMinutes) }
                StatCard(R.string.stats_chart_subjects) { SubjectBreakdown(stats.minutesBySubject, content.subjects) }
                StatCard(R.string.stats_chart_estimates) { EstimateComparison(content.accuracy, content.subjects) }
                StatCard(R.string.stats_chart_projects) {
                    if (content.projects.isEmpty()) {
                        Text(stringResource(R.string.stats_no_data))
                    } else {
                        content.projects.forEach { p ->
                            Text("${p.name} · ${p.done}/${p.total}", style = MaterialTheme.typography.bodyMedium)
                            LinearProgressIndicator(progress = { p.fraction }, modifier = Modifier.fillMaxWidth(), drawStopIndicator = {})
                        }
                    }
                }
            }
        }
    }
}

/** Text only, so that it reads the same in both themes and with a screen reader. */
@Composable
private fun EstimateComparison(accuracy: Map<String, EstimateAccuracy>, subjects: List<Subject>) {
    val compared = subjects.mapNotNull { s -> accuracy[s.id]?.let { s to it } }
    if (compared.isEmpty()) {
        Text(stringResource(R.string.stats_estimates_empty))
        return
    }
    compared.forEach { (subject, a) ->
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
            Text(subject.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(
                    R.string.stats_estimate_figures,
                    formatDuration(a.estimatedMinutes), formatDuration(a.trackedMinutes), a.factor,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GoalCard(stats: Stats) {
    StatCard(R.string.stats_weekly_goal) {
        if (stats.weeklyGoalMinutes <= 0) {
            Text(stringResource(R.string.stats_no_goal))
        } else {
            Text(
                stringResource(R.string.stats_goal_progress, formatDuration(stats.weekMinutes), formatDuration(stats.weeklyGoalMinutes)),
                style = MaterialTheme.typography.bodyLarge,
            )
            LinearProgressIndicator(progress = { stats.weekGoalProgress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), drawStopIndicator = {})
        }
    }
}

@Composable
fun StatCard(titleRes: Int, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun RowScope.Figure(labelRes: Int, value: String) {
    Column(Modifier.weight(1f)) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(labelRes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
