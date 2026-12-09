package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.testutil.task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarItemsTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val monday = LocalDate.of(2026, 1, 5)

    private fun session(start: String, minutes: Int, taskId: String = "a") =
        WorkSession("s", taskId, SessionStatus.PLANNED, Instant.parse(start), minutes, null, null)

    @Test
    fun sessionUsesLocalTimeZone() {
        // 22:30Z on Monday is 23:30 in Paris (UTC+1 in January)
        val item = buildWeekItems(monday, listOf(task("a")), listOf(session("2026-01-05T22:30:00Z", 30)), paris).single()
        assertEquals(monday, item.date)
        assertEquals(23 * 60 + 30, item.startMinute)
    }

    @Test
    fun sessionCrossingMidnightIsCut() {
        val item = buildWeekItems(monday, listOf(task("a")), listOf(session("2026-01-05T22:30:00Z", 120)), paris).single()
        assertEquals(30, item.durationMinutes)
    }

    @Test
    fun itemsOutsideWeekAreIgnored() {
        val items = buildWeekItems(monday, listOf(task("a")), listOf(session("2026-01-12T10:00:00Z", 60)), paris)
        assertEquals(emptyList<CalendarItem>(), items)
    }

    @Test
    fun deadlinesOfDoneTasksAreHidden() {
        val done = task("d", com.example.focusflow.domain.model.TaskStatus.DONE)
            .copy(dueAt = Instant.parse("2026-01-06T10:00:00Z"))
        val open = task("o").copy(dueAt = Instant.parse("2026-01-06T10:00:00Z"))
        assertEquals(listOf("o"), buildWeekItems(monday, listOf(done, open), emptyList(), paris).map { it.taskId })
    }
}
