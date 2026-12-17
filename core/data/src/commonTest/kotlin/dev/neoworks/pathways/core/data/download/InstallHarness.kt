package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.data.testing.FakeAppDirectories
import dev.neoworks.pathways.core.data.testing.FakeInstalledRegionStore
import dev.neoworks.pathways.core.data.testing.FakeServer
import dev.neoworks.pathways.core.data.testing.TestDispatchers
import dev.neoworks.pathways.core.data.testing.TestPackage
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import okio.ByteString
import okio.Path
import okio.fakefilesystem.FakeFileSystem

/** A [RegionInstaller] wired to a fake disk, a fake web server and a fake database. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class InstallHarness(scope: TestScope) {
    val fileSystem = FakeFileSystem()
    val directories = FakeAppDirectories(fileSystem)
    val server = FakeServer()
    val store = FakeInstalledRegionStore()
    val files = RegionFiles(directories)
    val states = DownloadStateStore()

    /** What the fake disk reports as free; null means the platform can't tell. */
    var freeBytes: Long? = Long.MAX_VALUE

    private val dispatchers = TestDispatchers(StandardTestDispatcher(scope.testScheduler))

    val installer = RegionInstaller(
        fetcher = FileFetcher(server.client(), fileSystem),
        files = files,
        store = store,
        storageSpace = { freeBytes },
        directories = directories,
        dispatchers = dispatchers,
    )
    val runner = RegionDownloadRunner(installer, states)

    fun publish(pack: TestPackage): CatalogRegion {
        pack.served.forEach { (url, bytes) -> server.serve(url, bytes) }
        return pack.region()
    }

    /** Installs [region] and returns every state reported on the way. */
    suspend fun install(region: CatalogRegion): Pair<InstallResult, List<DownloadState>> {
        val reported = mutableListOf<DownloadState>()
        val result = installer.install(region) { reported += it }
        return result to reported
    }

    fun regionPath(id: String, name: String): Path = directories.regions / id / name

    fun read(path: Path): ByteString = fileSystem.read(path) { readByteString() }

    fun installedFileNames(id: String): Set<String> = fileSystem.list(directories.regions / id).map { it.name }.toSet()

    fun downloadsDirectory(id: RegionId): Path = directories.downloads / id.value.replace('/', '~')
}
