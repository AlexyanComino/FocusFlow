package com.example.focusflow.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.focusflow.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun Instant.toLocalDate(): LocalDate = atZone(ZoneId.systemDefault()).toLocalDate()

fun LocalDate.endOfDay(): Instant = atTime(LocalTime.of(23, 59)).atZone(ZoneId.systemDefault()).toInstant()

fun Instant.withDate(date: LocalDate): Instant =
    atZone(ZoneId.systemDefault()).toLocalTime().atDate(date).atZone(ZoneId.systemDefault()).toInstant()

fun Instant.withTime(time: LocalTime): Instant =
    toLocalDate().atTime(time).atZone(ZoneId.systemDefault()).toInstant()

fun Instant.toLocalTime(): LocalTime = atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0)

fun formatTime(instant: Instant): String =
    instant.toLocalTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

fun formatDate(instant: Instant): String =
    instant.toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

/** Date picker returning the chosen calendar day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDatePickerDialog(initial: Instant?, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.toLocalDate()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    onPick(Instant.ofEpochMilli(state.selectedDateMillis!!).atZone(ZoneOffset.UTC).toLocalDate())
                },
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_action_cancel)) }
        },
    ) { DatePicker(state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(state) },
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_action_cancel)) }
        },
    )
}
