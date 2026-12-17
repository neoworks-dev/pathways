package dev.neoworks.pathways.core.data

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.Flow

/** The catalog of downloadable regions. */
interface RegionCatalogRepository {
    /** The last fetched catalog (cached across launches), or null before the first fetch. */
    val catalog: Flow<RegionCatalog?>

    /** Fetches the catalog from [dev.neoworks.pathways.core.common.AppConfig.catalogUrl]. */
    suspend fun refresh(): Result<Unit>
}

/** Regions stored on the device. Other modules read map, search and routing files through this. */
interface InstalledRegionRepository {
    val installed: Flow<List<InstalledRegion>>

    suspend fun delete(id: RegionId)
}

/** Downloads and installs region packages, in the background where the platform allows. */
interface RegionDownloader {
    /** Downloads in progress or failed; finished ones disappear and show up in [InstalledRegionRepository]. */
    val downloads: Flow<Map<RegionId, DownloadState>>

    /** Starts (or restarts, or updates to the newest version) the download of [region]. */
    fun download(region: CatalogRegion)

    fun cancel(id: RegionId)
}
