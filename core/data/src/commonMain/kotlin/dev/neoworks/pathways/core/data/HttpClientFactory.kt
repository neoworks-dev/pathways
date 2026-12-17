package dev.neoworks.pathways.core.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

/** The engine (OkHttp or Darwin) comes from the platform dependency. */
internal fun createHttpClient(): HttpClient = HttpClient {
    // No overall request timeout: a region download legitimately takes minutes.
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
        socketTimeoutMillis = SOCKET_TIMEOUT_MILLIS
    }
}

private const val CONNECT_TIMEOUT_MILLIS = 15_000L
private const val SOCKET_TIMEOUT_MILLIS = 30_000L
