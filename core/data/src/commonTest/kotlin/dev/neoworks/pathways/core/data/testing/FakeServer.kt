package dev.neoworks.pathways.core.data.testing

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import okio.ByteString

/** An in-memory web server that serves [files] by URL and honours `Range: bytes=N-`. */
class FakeServer(files: Map<String, ByteString> = emptyMap()) {
    private val files = files.toMutableMap()

    /** Range header values of every request, null where there was none; in order. */
    val requestedRanges = mutableListOf<String?>()
    val requestedUrls = mutableListOf<String>()

    /** When true every request answers 503, as if the server (or network) were down. */
    var down = false

    /** When true Range headers are ignored and the whole file is sent again with 200. */
    var ignoreRanges = false

    /** While set, requests wait for it to complete before being answered; lets a test keep a download in flight. */
    var gate: CompletableDeferred<Unit>? = null

    fun serve(url: String, content: ByteString) {
        files[url] = content
    }

    fun client(): HttpClient = HttpClient(
        MockEngine { request ->
            val url = request.url.toString()
            val range = request.headers[HttpHeaders.Range]
            requestedUrls += url
            requestedRanges += range
            gate?.await()
            val content = files[url]
            when {
                down -> respond("", HttpStatusCode.ServiceUnavailable)
                content == null -> respond("", HttpStatusCode.NotFound)
                range != null && !ignoreRanges -> {
                    val start = range.removePrefix("bytes=").substringBefore('-').toInt()
                    respond(
                        content = content.substring(start).toByteArray(),
                        status = HttpStatusCode.PartialContent,
                        headers = headersOf(HttpHeaders.ContentRange, "bytes $start-${content.size - 1}/${content.size}"),
                    )
                }
                else -> respond(content.toByteArray(), HttpStatusCode.OK)
            }
        },
    )
}
