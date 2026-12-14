package com.example.focusflow.data

import com.example.focusflow.data.remote.fetchAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PagingTest {
    /** A server that returns at most [maxRows] of [rows] per request. */
    private fun server(rows: List<Int>, maxRows: Int): suspend (Long, Long) -> List<Int> = { from, to ->
        rows.drop(from.toInt()).take(minOf((to - from + 1).toInt(), maxRows))
    }

    @Test
    fun readsEveryPage() = runTest {
        val rows = (1..2500).toList()
        assertEquals(rows, fetchAll(page = server(rows, 1000)))
    }

    @Test
    fun readsEverythingWhenTheServerCapIsLowerThanThePage() = runTest {
        val rows = (1..250).toList()
        assertEquals(rows, fetchAll(page = server(rows, 100)))
    }

    @Test
    fun anEmptyTableIsAnEmptyList() = runTest {
        assertEquals(emptyList<Int>(), fetchAll(page = server(emptyList(), 1000)))
    }
}
