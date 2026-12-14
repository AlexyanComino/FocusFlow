package com.example.focusflow.data.remote

/**
 * Reads a whole table: Supabase silently cuts a response at its row limit (1000 by default).
 * [page] must return rows `from..to` in a stable order. Stops on an empty page, so it also works
 * when the server's limit is lower than [pageSize].
 */
suspend fun <T> fetchAll(pageSize: Int = 1000, page: suspend (from: Long, to: Long) -> List<T>): List<T> {
    val all = mutableListOf<T>()
    do {
        val rows = page(all.size.toLong(), all.size + pageSize - 1L)
        all += rows
    } while (rows.isNotEmpty())
    return all
}
