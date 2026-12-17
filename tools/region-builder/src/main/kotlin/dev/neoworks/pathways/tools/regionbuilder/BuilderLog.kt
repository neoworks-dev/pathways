package dev.neoworks.pathways.tools.regionbuilder

import kotlin.time.Duration
import kotlin.time.TimeSource

/** Progress output of the builder; stdout, so it can be redirected to a log file. */
internal object BuilderLog {
    fun info(message: String) = println(message)

    fun step(name: String) = println("\n== $name")

    /** Runs [block] and reports how long it took. */
    inline fun <T> timed(label: String, block: () -> T): T {
        val start = TimeSource.Monotonic.markNow()
        val result = block()
        info("$label took ${start.elapsedNow().readable()}")
        return result
    }
}

internal fun Duration.readable(): String = toComponents { minutes, seconds, _ ->
    if (minutes >
        0
    ) {
        "${minutes}m ${seconds}s"
    } else {
        "${seconds}s"
    }
}

/** "41.2 MB": a size for humans, binary megabytes as file managers show them. */
internal fun Long.readableSize(): String = when {
    this >= BYTES_PER_MB -> "%.1f MB".format(this.toDouble() / BYTES_PER_MB)
    this >= BYTES_PER_KB -> "%.1f KB".format(this.toDouble() / BYTES_PER_KB)
    else -> "$this B"
}

private const val BYTES_PER_KB = 1024L
private const val BYTES_PER_MB = 1024L * 1024L
