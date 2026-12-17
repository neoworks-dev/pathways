package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.model.DownloadFailure
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okio.BufferedSink
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.buffer
import okio.use

/**
 * Downloads one file, resuming a partial download with an HTTP `Range` request.
 *
 * While in flight the bytes are in `<target>.part`; the file is renamed to its
 * final name only when complete, so a file at the final name is always whole
 * (though not yet verified).
 */
internal class FileFetcher(private val http: HttpClient, private val fileSystem: FileSystem) {
    /**
     * Fetches [url] to [target]. [onProgress] gets the number of bytes of this file on disk so far.
     * Throws [InstallException]: [DownloadFailure.Network] for anything on the wire,
     * [DownloadFailure.NotEnoughStorage] when writing fails.
     */
    suspend fun fetch(url: String, target: Path, expectedSizeBytes: Long, onProgress: (Long) -> Unit) {
        if (fileSystem.exists(target)) {
            onProgress(sizeOf(target))
            return
        }
        val partial = requireNotNull(target.parent) { "download target has no directory: $target" } / "${target.name}$PARTIAL_SUFFIX"
        var resumeFrom = if (fileSystem.exists(partial)) sizeOf(partial) else 0L
        if (resumeFrom > expectedSizeBytes) {
            fileSystem.delete(partial)
            resumeFrom = 0
        }
        if (resumeFrom < expectedSizeBytes) {
            transfer(url, partial, resumeFrom, onProgress)
        }
        fileSystem.atomicMove(partial, target)
    }

    private suspend fun transfer(url: String, partial: Path, resumeFrom: Long, onProgress: (Long) -> Unit) {
        try {
            http.prepareGet(url) {
                if (resumeFrom > 0) header(HttpHeaders.Range, "bytes=$resumeFrom-")
            }.execute { response ->
                when {
                    response.status == HttpStatusCode.PartialContent && resumeFrom > 0 -> write(
                        response,
                        partial,
                        append = true,
                        resumeFrom,
                        onProgress,
                    )
                    response.status == HttpStatusCode.OK -> write(response, partial, append = false, 0, onProgress)
                    response.status == HttpStatusCode.RequestedRangeNotSatisfiable -> {
                        // Our partial file doesn't match what the server has; start over next time.
                        fileSystem.delete(partial)
                        throw InstallException(DownloadFailure.Network)
                    }
                    else -> throw InstallException(DownloadFailure.Network, IllegalStateException("HTTP ${response.status}"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: InstallException) {
            throw e
        } catch (e: Exception) {
            throw InstallException(DownloadFailure.Network, e)
        }
    }

    private suspend fun write(response: HttpResponse, partial: Path, append: Boolean, startBytes: Long, onProgress: (Long) -> Unit) {
        val channel = response.bodyAsChannel()
        val buffer = ByteArray(CHUNK_BYTES)
        var written = startBytes
        var reported = startBytes
        openSink(partial, append).use { sink ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read < 0) break
                diskWrite { sink.write(buffer, 0, read).emitCompleteSegments() }
                written += read
                if (written - reported >= PROGRESS_STEP_BYTES) {
                    reported = written
                    onProgress(written)
                }
            }
            diskWrite { sink.flush() }
        }
        onProgress(written)
    }

    /** Local writes mostly fail because the disk is full, so say that instead of blaming the network. */
    private inline fun <T> diskWrite(block: () -> T): T {
        try {
            return block()
        } catch (e: IOException) {
            throw InstallException(DownloadFailure.NotEnoughStorage, e)
        }
    }

    private fun openSink(partial: Path, append: Boolean): BufferedSink = diskWrite {
        (if (append) fileSystem.appendingSink(partial) else fileSystem.sink(partial)).buffer()
    }

    private fun sizeOf(path: Path): Long = fileSystem.metadata(path).size ?: 0L

    private companion object {
        const val PARTIAL_SUFFIX = ".part"
        const val CHUNK_BYTES = 64 * 1024
        const val PROGRESS_STEP_BYTES = 256 * 1024L
    }
}
