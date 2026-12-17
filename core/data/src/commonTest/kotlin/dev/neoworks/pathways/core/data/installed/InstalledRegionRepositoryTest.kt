package dev.neoworks.pathways.core.data.installed

import dev.neoworks.pathways.core.data.download.InstallHarness
import dev.neoworks.pathways.core.data.testing.TestDispatchers
import dev.neoworks.pathways.core.data.testing.TestPackage
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class InstalledRegionRepositoryTest {
    private val germany = RegionId("europe/germany")
    private val bremen = RegionId("europe/germany/bremen")
    private val version = LocalDate(2026, 12, 1)

    @Test
    fun `lists installed regions with their current directory`() = runTest {
        val harness = InstallHarness(this)
        harness.install(harness.publish(TestPackage(bremen, version)))
        // As if the app container moved since the region was installed.
        harness.store.upsert(
            checkNotNull(harness.store.get(bremen)).copy(directory = "/old/container/bremen"),
            Instant.fromEpochMilliseconds(0),
        )

        val installed = repository(harness).installed.first()

        assertEquals(listOf("/data/regions/europe/germany/bremen"), installed.map { it.directory })
    }

    @Test
    fun `deleting removes the row and the files but not child regions`() = runTest {
        val harness = InstallHarness(this)
        harness.install(harness.publish(TestPackage(bremen, version)))
        harness.install(harness.publish(TestPackage(germany, version)))
        val repository = repository(harness)

        repository.delete(germany)

        assertEquals(listOf(bremen), repository.installed.first().map { it.id })
        assertFalse(harness.fileSystem.exists(harness.regionPath("europe/germany", "map.pmtiles")))
        assertFalse(harness.fileSystem.exists(harness.regionPath("europe/germany", "routing")))
        assertTrue(harness.fileSystem.exists(harness.regionPath("europe/germany/bremen", "map.pmtiles")))
    }

    @Test
    fun `deleting the last region leaves no empty directories`() = runTest {
        val harness = InstallHarness(this)
        harness.install(harness.publish(TestPackage(bremen, version)))

        repository(harness).delete(bremen)

        assertEquals(emptyList(), harness.fileSystem.list(harness.directories.regions).filter { it.name != ".staging" })
    }

    private fun TestScope.repository(harness: InstallHarness) = DefaultInstalledRegionRepository(
        store = harness.store,
        files = harness.files,
        dispatchers = TestDispatchers(StandardTestDispatcher(testScheduler)),
    )
}
