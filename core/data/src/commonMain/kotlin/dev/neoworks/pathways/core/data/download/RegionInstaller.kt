package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.database.InstalledRegionStore
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFile
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.model.RegionPackage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import okio.IOException
import kotlin.time.Clock

/** How an install ended; a cancelled install doesn't end, it throws [CancellationException]. */
internal sealed interface InstallResult {
    data object Installed : InstallResult

    data class Failed(val reason: DownloadFailure) : InstallResult
}

/**
 * Downloads a region's package files, verifies them and swaps them in for the
 * region's current files (see docs/REGION_PACKAGES.md, "On the device").
 */
internal class RegionInstaller(
    private val fetcher: FileFetcher,
    private val files: RegionFiles,
    private val store: InstalledRegionStore,
    private val storageSpace: StorageSpace,
    private val directories: AppDirectories,
    private val dispatchers: AppDispatchers,
    private val clock: Clock = Clock.System,
) {
    private val fileSystem get() = directories.fileSystem

    suspend fun install(region: CatalogRegion, onState: (DownloadState) -> Unit): InstallResult = withContext(dispatchers.io) {
        val regionPackage = region.regionPackage ?: return@withContext InstallResult.Failed(DownloadFailure.Unknown)
        try {
            files.ensureRecovered()
            val downloads = files.downloadDirectory(region.id, regionPackage.version.toString())
            checkFreeSpace(regionPackage, downloads)
            download(regionPackage, downloads, onState)
            onState(DownloadState.Installing)
            verify(regionPackage, downloads)
            stage(region, regionPackage, downloads)
            commit(region, regionPackage)
            InstallResult.Installed
        } catch (e: CancellationException) {
            throw e
        } catch (e: InstallException) {
            InstallResult.Failed(e.reason)
        } catch (_: IOException) {
            InstallResult.Failed(DownloadFailure.Unknown)
        }
    }

    /** Deletes what a cancelled download left behind. */
    suspend fun discardDownloads(id: RegionId) = withContext(dispatchers.io) {
        files.deleteDownloads(id)
    }

    private fun checkFreeSpace(regionPackage: RegionPackage, downloads: okio.Path) {
        val alreadyDownloaded = regionPackage.files.sumOf { file -> bytesOnDisk(downloads, file).coerceAtMost(file.sizeBytes) }
        val routingBytes = regionPackage.files.filter { it.kind == PackageFileKind.Routing }.sumOf { it.sizeBytes }
        // The zip stays until it is unpacked, and the unpacked graph is assumed to be about twice its size.
        val required = regionPackage.sizeBytes - alreadyDownloaded + routingBytes * EXTRACTED_SIZE_FACTOR + HEADROOM_BYTES
        val available = storageSpace.freeBytes(downloads) ?: return
        if (available < required) throw InstallException(DownloadFailure.NotEnoughStorage)
    }

    private fun bytesOnDisk(downloads: okio.Path, file: PackageFile): Long {
        val name = file.kind.downloadName
        return listOf(downloads / name, downloads / "$name.part")
            .firstOrNull(fileSystem::exists)
            ?.let { fileSystem.metadata(it).size }
            ?: 0L
    }

    private suspend fun download(regionPackage: RegionPackage, downloads: okio.Path, onState: (DownloadState) -> Unit) {
        val total = regionPackage.sizeBytes
        var completedBytes = 0L
        onState(DownloadState.Downloading(downloadedBytes = 0, totalBytes = total))
        for (file in regionPackage.files) {
            fetcher.fetch(file.url, downloads / file.kind.downloadName, file.sizeBytes) { fileBytes ->
                onState(DownloadState.Downloading(downloadedBytes = completedBytes + fileBytes, totalBytes = total))
            }
            completedBytes += file.sizeBytes
        }
    }

    private fun verify(regionPackage: RegionPackage, downloads: okio.Path) {
        for (file in regionPackage.files) {
            val path = downloads / file.kind.downloadName
            val intact = fileSystem.metadata(path).size == file.sizeBytes &&
                fileSystem.sha256Hex(path).equals(file.sha256, ignoreCase = true)
            if (!intact) {
                // Resuming onto bad bytes would fail again, so the next attempt starts from zero.
                fileSystem.delete(path)
                throw InstallException(DownloadFailure.Corrupted)
            }
        }
    }

    private fun stage(region: CatalogRegion, regionPackage: RegionPackage, downloads: okio.Path) {
        val staging = files.newStagingDirectory(region.id)
        for (file in regionPackage.files) {
            val downloaded = downloads / file.kind.downloadName
            when (file.kind) {
                PackageFileKind.Routing -> {
                    fileSystem.extractZip(downloaded, staging / file.kind.installedName)
                    fileSystem.delete(downloaded)
                }
                else -> fileSystem.atomicMove(downloaded, staging / file.kind.installedName)
            }
        }
    }

    private suspend fun commit(region: CatalogRegion, regionPackage: RegionPackage) {
        files.commit(region.id)
        val kinds = regionPackage.files.map { it.kind }.toSet()
        store.upsert(
            InstalledRegion(
                id = region.id,
                name = region.name,
                bounds = region.bounds,
                version = regionPackage.version,
                sizeBytes = files.sizeOnDisk(region.id, kinds),
                directory = files.regionDirectory(region.id).toString(),
                kinds = kinds,
            ),
            installedAt = clock.now(),
        )
        files.deleteDownloads(region.id)
    }

    private companion object {
        const val EXTRACTED_SIZE_FACTOR = 2L
        const val HEADROOM_BYTES = 64L * 1024 * 1024
    }
}
