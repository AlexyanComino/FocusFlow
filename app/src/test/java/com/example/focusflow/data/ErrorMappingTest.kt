package com.example.focusflow.data

import io.github.jan.supabase.auth.exception.AuthErrorCode
import com.example.focusflow.data.remote.authErrorToAppError
import com.example.focusflow.core.AppError
import com.example.focusflow.data.remote.httpStatusToAppError
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.data.remote.toAppError
import com.example.focusflow.data.task.TaskDto
import com.example.focusflow.data.task.toDomain
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.TaskStatus
import java.io.IOException
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorMappingTest {
    @Test
    fun appErrorIsKept() {
        val e = AppError.Validation("x")
        assertSame(e, e.toAppError())
    }

    @Test
    fun ioIsNetwork() = assertTrue(IOException().toAppError() is AppError.Network)

    @Test
    fun http401IsAuthExpired() =
        assertTrue(httpStatusToAppError(401, Exception()) is AppError.AuthExpired)

    @Test
    fun http409IsValidation() =
        assertTrue(httpStatusToAppError(409, Exception()) is AppError.Validation)

    @Test
    fun otherIsUnknownAndHidesTheRawMessage() {
        val e = IllegalStateException("boom").toAppError()
        assertTrue(e is AppError.Unknown)
        assertEquals(AppError.Unknown().message, e.message)
    }

    @Test
    fun wrongPasswordHasAReadableMessage() = assertEquals(
        "Wrong email or password.",
        authErrorToAppError(AuthErrorCode.InvalidCredentials, Exception("URL: https://x, Headers: apikey")).message,
    )

    @Test
    fun runCatchingAppWrapsFailures() {
        val result = runCatchingApp { throw IOException() }
        assertTrue(result.exceptionOrNull() is AppError.Network)
    }

    @Test
    fun taskDtoMapsToDomain() {
        val task = TaskDto(
            "1", "t", "", "exam", null, "p", "2026-01-10T12:00:00+00:00",
            "high", 90, "in_progress", null,
        ).toDomain()
        assertEquals(Priority.HIGH, task.priority)
        assertEquals(TaskStatus.IN_PROGRESS, task.status)
        assertEquals(Instant.parse("2026-01-10T12:00:00Z"), task.dueAt)
    }
}
