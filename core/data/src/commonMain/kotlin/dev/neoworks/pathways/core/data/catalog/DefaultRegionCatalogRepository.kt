package dev.neoworks.pathways.core.data.catalog

import dev.neoworks.pathways.core.common.AppConfig
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.CatalogException
import dev.neoworks.pathways.core.data.RegionCatalogRepository
import dev.neoworks.pathways.core.model.RegionCatalog
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class DefaultRegionCatalogRepository(
    private val http: HttpClient,
    private val config: AppConfig,
    private val cache: CatalogCache,
    private val parser: CatalogParser,
    private val dispatchers: AppDispatchers,
) : RegionCatalogRepository {
    private val latest = MutableStateFlow<RegionCatalog?>(null)
    private val cacheLoadMutex = Mutex()
    private var cacheLoaded = false

    override val catalog: Flow<RegionCatalog?> = flow {
        loadCacheOnce()
        emitAll(latest)
    }

    override suspend fun refresh(): Result<Unit> = withContext(dispatchers.io) {
        fetch().mapCatching { text ->
            val parsed = parser.parse(text, config.catalogUrl).getOrThrow()
            cache.write(text)
            latest.value = parsed
        }
    }

    private suspend fun fetch(): Result<String> = try {
        val response = http.get(config.catalogUrl) { header(HttpHeaders.Accept, "application/json") }
        if (response.status.isSuccess()) {
            Result.success(response.bodyAsText())
        } else {
            Result.failure(CatalogException.Network(IllegalStateException("HTTP ${response.status}")))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(CatalogException.Network(e))
    }

    private suspend fun loadCacheOnce() {
        cacheLoadMutex.withLock {
            if (cacheLoaded) return
            cacheLoaded = true
            // A refresh that finished first is newer than whatever is on disk.
            if (latest.value != null) return
            val cachedText = withContext(dispatchers.io) { cache.read() } ?: return
            // A cache this app can't read (written by a newer version, say) is as good as none.
            parser.parse(cachedText, config.catalogUrl).onSuccess { latest.compareAndSet(null, it) }
        }
    }
}
