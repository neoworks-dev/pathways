package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.data.testing.TestPackage
import dev.neoworks.pathways.core.data.testing.awaitUntil
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class InProcessRegionDownloaderTest {
    private val bremen = RegionId("europe/germany/bremen")
    private val version = LocalDate(2026, 12, 1)

    private fun TestScope.downloader(harness: InstallHarness) = InProcessRegionDownloader(harness.runner, harness.states, backgroundScope)

    private suspend fun InstallHarness.awaitInstalled() = awaitUntil { bremen in store.ids && states.states.value.isEmpty() }

    @Test
    fun `a finished download disappears from the list and shows up as installed`() = runTest {
        val harness = InstallHarness(this)

        downloader(harness).download(harness.publish(TestPackage(bremen, version)))
        harness.awaitInstalled()

        assertEquals(emptyMap(), harness.states.states.value)
    }

    @Test
    fun `a failed download stays visible as Failed until retried`() = runTest {
        val harness = InstallHarness(this)
        val downloader = downloader(harness)
        val region = harness.publish(TestPackage(bremen, version))
        harness.server.down = true

        downloader.download(region)
        awaitUntil { harness.states.states.value[bremen] is DownloadState.Failed }

        assertEquals(DownloadState.Failed(DownloadFailure.Network), harness.states.states.value[bremen])

        harness.server.down = false
        downloader.download(region)
        harness.awaitInstalled()
    }

    @Test
    fun `tapping download twice runs one download`() = runTest {
        val harness = InstallHarness(this)
        val downloader = downloader(harness)
        val region = harness.publish(TestPackage(bremen, version))

        downloader.download(region)
        downloader.download(region)
        harness.awaitInstalled()

        assertEquals(1, harness.server.requestedUrls.count { it.endsWith("map.pmtiles") })
    }

    @Test
    fun `cancelling forgets the download and deletes the partial files`() = runTest {
        val harness = InstallHarness(this)
        val downloader = downloader(harness)
        val region = harness.publish(TestPackage(bremen, version))
        harness.server.gate = CompletableDeferred()
        harness.fileSystem.write(harness.files.downloadDirectory(bremen, version.toString()) / "map.pmtiles.part") { writeUtf8("partial") }
        downloader.download(region)
        awaitUntil { harness.states.states.value[bremen] is DownloadState.Downloading && harness.server.requestedUrls.isNotEmpty() }

        downloader.cancel(bremen)
        awaitUntil { harness.states.states.value.isEmpty() && !harness.fileSystem.exists(harness.downloadsDirectory(bremen)) }

        assertFalse(bremen in harness.store.ids)
    }

    @Test
    fun `the runner leaves a failure in the state store`() = runTest {
        val harness = InstallHarness(this)
        val region = harness.publish(TestPackage(bremen, version))
        harness.server.down = true

        val result = harness.runner.run(region)

        assertIs<InstallResult.Failed>(result)
        assertTrue(harness.states.states.value[bremen] is DownloadState.Failed)
    }
}
