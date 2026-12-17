package dev.neoworks.pathways.core.data.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Waits in real time until [condition] holds. The mock web server answers on its own threads, so
 * virtual time (`advanceUntilIdle`) can't tell when a download is done.
 */
suspend fun awaitUntil(condition: () -> Boolean) {
    withContext(Dispatchers.Default) {
        withTimeout(WAIT_LIMIT_MILLIS) {
            while (!condition()) delay(POLL_MILLIS)
        }
    }
}

private const val WAIT_LIMIT_MILLIS = 10_000L
private const val POLL_MILLIS = 5L
