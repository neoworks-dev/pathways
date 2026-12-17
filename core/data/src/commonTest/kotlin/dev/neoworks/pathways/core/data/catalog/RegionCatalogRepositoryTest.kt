package dev.neoworks.pathways.core.data.catalog

import dev.neoworks.pathways.core.data.CatalogException
import dev.neoworks.pathways.core.data.testing.CATALOG_URL
import dev.neoworks.pathways.core.data.testing.FakeAppDirectories
import dev.neoworks.pathways.core.data.testing.FakeServer
import dev.neoworks.pathways.core.data.testing.TestDispatchers
import dev.neoworks.pathways.core.data.testing.testConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.encodeUtf8
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RegionCatalogRepositoryTest {
    private val directories = FakeAppDirectories()
    private val server = FakeServer(mapOf(CATALOG_URL to CATALOG.encodeUtf8()))

    private fun TestScope.newRepository() = DefaultRegionCatalogRepository(
        http = server.client(),
        config = testConfig,
        cache = CatalogCache(directories),
        parser = CatalogParser(),
        dispatchers = TestDispatchers(StandardTestDispatcher(testScheduler)),
    )

    @Test
    fun `has no catalog before the first refresh`() = runTest {
        assertNull(newRepository().catalog.first())
    }

    @Test
    fun `refresh publishes the catalog`() = runTest {
        val repository = newRepository()

        assertTrue(repository.refresh().isSuccess)

        assertEquals(listOf("europe"), repository.catalog.first()?.regions?.map { it.id.value })
    }

    @Test
    fun `a new repository starts from the cache and browsing works offline`() = runTest {
        newRepository().refresh()
        server.down = true

        val afterRestart = newRepository()

        assertEquals(listOf("europe"), afterRestart.catalog.first()?.regions?.map { it.id.value })
        assertIs<CatalogException.Network>(afterRestart.refresh().exceptionOrNull())
        assertEquals(1, afterRestart.catalog.first()?.regions?.size, "a failed refresh keeps the old catalog")
    }

    @Test
    fun `refresh fails with Network without cache when the server is unreachable`() = runTest {
        server.down = true
        val repository = newRepository()

        assertIs<CatalogException.Network>(repository.refresh().exceptionOrNull())
        assertNull(repository.catalog.first())
    }

    @Test
    fun `a catalog with a newer schema is refused and not cached`() = runTest {
        server.serve(CATALOG_URL, """{"schemaVersion": 99, "regions": []}""".encodeUtf8())
        val repository = newRepository()

        assertIs<CatalogException.UnsupportedSchema>(repository.refresh().exceptionOrNull())
        assertNull(newRepository().catalog.first())
    }

    private companion object {
        val CATALOG = """
            {
              "schemaVersion": 1,
              "generatedAt": "2026-12-01T04:00:00Z",
              "regions": [{ "id": "europe", "name": "Europe", "bbox": [-25.0, 34.0, 45.0, 72.0] }]
            }
        """.trimIndent()
    }
}
