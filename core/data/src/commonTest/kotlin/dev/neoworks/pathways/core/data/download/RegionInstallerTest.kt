package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.data.testing.TestPackage
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.ByteString.Companion.encodeUtf8
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RegionInstallerTest {
    private val bremen = RegionId("europe/germany/bremen")
    private val v1 = LocalDate(2026, 11, 1)
    private val v2 = LocalDate(2026, 12, 1)

    @Test
    fun `downloads verifies unpacks and installs a region`() = runTest {
        val harness = InstallHarness(this)
        val pack = TestPackage(bremen, v1)

        val (result, states) = harness.install(harness.publish(pack))

        assertEquals(InstallResult.Installed, result)
        assertEquals(pack.mapBytes, harness.read(harness.regionPath("europe/germany/bremen", "map.pmtiles")))
        assertEquals(pack.searchBytes, harness.read(harness.regionPath("europe/germany/bremen", "search.sqlite")))
        assertEquals("n".repeat(500).encodeUtf8(), harness.read(harness.regionPath("europe/germany/bremen", "routing/nodes")))
        assertEquals("e".repeat(500).encodeUtf8(), harness.read(harness.regionPath("europe/germany/bremen", "routing/sub/edges")))
        val installed = assertNotNull(harness.store.get(bremen))
        assertEquals(v1, installed.version)
        assertEquals(PackageFileKind.entries.toSet(), installed.kinds)
        assertEquals(pack.mapBytes.size + pack.searchBytes.size + 1000L, installed.sizeBytes)
        assertEquals("/data/regions/europe/germany/bremen", installed.directory)
        assertFalse(harness.fileSystem.exists(harness.downloadsDirectory(bremen)), "downloads are cleaned up")
        assertFalse(harness.fileSystem.exists(harness.directories.regions / ".staging" / "europe~germany~bremen"))
        harness.fileSystem.checkNoOpenFiles()

        val total = pack.region().regionPackage?.sizeBytes
        assertEquals(DownloadState.Downloading(0, total ?: 0), states.first())
        assertEquals(DownloadState.Downloading(total ?: 0, total ?: 0), states.filterIsInstance<DownloadState.Downloading>().last())
        assertEquals(DownloadState.Installing, states.last())
    }

    @Test
    fun `progress never goes backwards`() = runTest {
        val harness = InstallHarness(this)

        val (_, states) = harness.install(harness.publish(TestPackage(bremen, v1)))

        val downloaded = states.filterIsInstance<DownloadState.Downloading>().map { it.downloadedBytes }
        assertEquals(downloaded.sorted(), downloaded)
    }

    @Test
    fun `a wrong hash fails with Corrupted and installs nothing`() = runTest {
        val harness = InstallHarness(this)
        val pack = TestPackage(bremen, v1)
        pack.served.forEach { (url, bytes) -> harness.server.serve(url, bytes) }

        val (result, _) = harness.install(pack.region(corruptHash = PackageFileKind.Search))

        assertEquals(InstallResult.Failed(DownloadFailure.Corrupted), result)
        assertEquals(null, harness.store.get(bremen))
        assertFalse(harness.fileSystem.exists(harness.directories.regions / "europe"))
    }

    @Test
    fun `resumes a partial download with a Range request`() = runTest {
        val harness = InstallHarness(this)
        val pack = TestPackage(bremen, v1)
        val region = harness.publish(pack)
        val partial = harness.files.downloadDirectory(bremen, v1.toString()) / "map.pmtiles.part"
        harness.fileSystem.write(partial) { write(pack.mapBytes.substring(0, 700)) }

        val (result, _) = harness.install(region)

        assertEquals(InstallResult.Installed, result)
        val mapRequest = harness.server.requestedUrls.indexOf(pack.url(PackageFileKind.Map))
        assertEquals("bytes=700-", harness.server.requestedRanges[mapRequest])
        assertEquals(pack.mapBytes, harness.read(harness.regionPath("europe/germany/bremen", "map.pmtiles")))
    }

    @Test
    fun `restarts from zero when the server ignores the Range header`() = runTest {
        val harness = InstallHarness(this)
        val pack = TestPackage(bremen, v1)
        val region = harness.publish(pack)
        harness.server.ignoreRanges = true
        val partial = harness.files.downloadDirectory(bremen, v1.toString()) / "map.pmtiles.part"
        harness.fileSystem.write(partial) { write(pack.mapBytes.substring(0, 700)) }

        val (result, _) = harness.install(region)

        assertEquals(InstallResult.Installed, result)
        assertEquals(pack.mapBytes, harness.read(harness.regionPath("europe/germany/bremen", "map.pmtiles")))
    }

    @Test
    fun `does not start without enough free space`() = runTest {
        val harness = InstallHarness(this)
        val region = harness.publish(TestPackage(bremen, v1))
        harness.freeBytes = 1_000

        val (result, states) = harness.install(region)

        assertEquals(InstallResult.Failed(DownloadFailure.NotEnoughStorage), result)
        assertTrue(harness.server.requestedUrls.isEmpty())
        assertTrue(states.isEmpty())
    }

    @Test
    fun `an unreachable server fails with Network`() = runTest {
        val harness = InstallHarness(this)
        val region = harness.publish(TestPackage(bremen, v1))
        harness.server.down = true

        val (result, _) = harness.install(region)

        assertEquals(InstallResult.Failed(DownloadFailure.Network), result)
        assertEquals(null, harness.store.get(bremen))
    }

    @Test
    fun `a failed attempt can be repeated and finishes`() = runTest {
        val harness = InstallHarness(this)
        val region = harness.publish(TestPackage(bremen, v1))
        harness.server.down = true
        harness.install(region)
        harness.server.down = false

        val (result, _) = harness.install(region)

        assertEquals(InstallResult.Installed, result)
    }

    @Test
    fun `updating swaps in the new version and drops the old files`() = runTest {
        val harness = InstallHarness(this)
        harness.install(harness.publish(TestPackage(bremen, v1)))
        val newer = TestPackage(bremen, v2, routingEntries = mapOf("only-in-v2" to "x"))

        val (result, _) = harness.install(harness.publish(newer))

        assertEquals(InstallResult.Installed, result)
        assertEquals(newer.mapBytes, harness.read(harness.regionPath("europe/germany/bremen", "map.pmtiles")))
        assertEquals(
            setOf("only-in-v2"),
            harness.fileSystem.list(harness.regionPath("europe/germany/bremen", "routing")).map {
                it.name
            }.toSet(),
        )
        assertEquals(v2, harness.store.get(bremen)?.version)
        assertFalse(harness.fileSystem.exists(harness.directories.regions / ".staging" / "europe~germany~bremen"))
    }

    @Test
    fun `a parent region and its child live side by side`() = runTest {
        val harness = InstallHarness(this)
        val germany = RegionId("europe/germany")
        harness.install(harness.publish(TestPackage(bremen, v1)))
        harness.install(harness.publish(TestPackage(germany, v1)))

        // Updating the parent must not touch the child's directory.
        val (result, _) = harness.install(harness.publish(TestPackage(germany, v2)))

        assertEquals(InstallResult.Installed, result)
        assertEquals(setOf("bremen", "map.pmtiles", "search.sqlite", "routing"), harness.installedFileNames("europe/germany"))
        assertTrue(harness.fileSystem.exists(harness.regionPath("europe/germany/bremen", "map.pmtiles")))
    }

    @Test
    fun `a region without a package cannot be installed`() = runTest {
        val harness = InstallHarness(this)
        val grouping = TestPackage(RegionId("europe"), v1).region().copy(regionPackage = null)

        val (result, _) = harness.install(grouping)

        assertIs<InstallResult.Failed>(result)
    }
}
