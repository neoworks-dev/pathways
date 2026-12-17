package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CancellationException

/**
 * Runs one region's install and keeps the [DownloadStateStore] up to date. The
 * platform decides where it runs (see the platform `RegionDownloader`s).
 */
internal class RegionDownloadRunner(private val installer: RegionInstaller, private val states: DownloadStateStore) {
    /** Returns when the install finished or failed; a failure stays in the store until the next attempt. */
    suspend fun run(region: CatalogRegion): InstallResult {
        states.set(region.id, DownloadState.Queued)
        try {
            val result = installer.install(region) { states.set(region.id, it) }
            when (result) {
                InstallResult.Installed -> states.clear(region.id)
                is InstallResult.Failed -> states.set(region.id, DownloadState.Failed(result.reason))
            }
            return result
        } catch (e: CancellationException) {
            states.clear(region.id)
            throw e
        }
    }

    /** Forgets a cancelled download and deletes its partial files. */
    suspend fun discard(id: RegionId) {
        states.clear(id)
        installer.discardDownloads(id)
    }
}
