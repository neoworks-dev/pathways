package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.datetime.LocalDate

internal enum class RegionsTab { Browse, Downloaded }

/** Why the region list could not be loaded or refreshed. */
internal enum class CatalogProblem {
    /** No connection or the server did not answer. */
    Offline,

    /** The catalog needs a newer app. */
    AppTooOld,

    /** The server sent something that is not a catalog. */
    Invalid,
}

internal sealed interface CatalogStatus {
    data object Loading : CatalogStatus

    data object Ready : CatalogStatus

    /** There is no catalog to show at all: never fetched, and fetching failed. */
    data class Unavailable(val problem: CatalogProblem) : CatalogStatus
}

/** What the user can see and do with one region. */
internal sealed interface RegionStatus {
    /** A grouping node such as a continent: nothing to download. */
    data object NotDownloadable : RegionStatus

    data object Available : RegionStatus

    data object Installed : RegionStatus

    data class UpdateAvailable(val installedVersion: LocalDate, val newVersion: LocalDate) : RegionStatus

    data object Queued : RegionStatus

    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : RegionStatus {
        val fraction: Float get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    }

    data object Installing : RegionStatus

    data class Failed(val reason: DownloadFailure) : RegionStatus

    /** True while a download is under way, which the user can cancel. */
    val isActive: Boolean get() = this is Queued || this is Downloading || this is Installing
}

/** One line of the region browser. */
internal data class BrowseRow(
    val id: RegionId,
    val name: String,
    /** Names of the parents, e.g. `Europe › Germany`; only set for search results, which are not nested. */
    val path: String?,
    /** How many regions it contains; opening it shows them. */
    val childCount: Int,
    /** Download size of this region itself, if it has a package. */
    val sizeBytes: Long?,
    val status: RegionStatus,
)

/** A folder in the path from the top of the catalog to the open folder. */
internal data class Crumb(val id: RegionId, val name: String)

internal data class InstalledRow(
    val id: RegionId,
    val name: String,
    val sizeBytes: Long,
    val version: LocalDate,
    /** [RegionStatus.Installed], [RegionStatus.UpdateAvailable], or the progress of an update. */
    val status: RegionStatus,
)

internal data class DownloadedState(
    val installed: List<InstalledRow> = emptyList(),
    /** Downloads of regions that are not installed yet; these are not in [installed]. */
    val inProgress: List<BrowseRow> = emptyList(),
    val totalBytes: Long = 0,
)

/** The region the user is asked to confirm deleting. */
internal data class DeletionRequest(val id: RegionId, val name: String, val sizeBytes: Long)

internal data class RegionsUiState(
    val tab: RegionsTab = RegionsTab.Browse,
    val query: String = "",
    val catalog: CatalogStatus = CatalogStatus.Loading,
    val isRefreshing: Boolean = false,
    /** A refresh failed but an older catalog is still shown. */
    val staleCatalogProblem: CatalogProblem? = null,
    /** Open folders from the top; empty at the top level. Unused while searching. */
    val breadcrumb: List<Crumb> = emptyList(),
    /** The open folder's contents, or the search results when [query] is not blank. */
    val browseRows: List<BrowseRow> = emptyList(),
    val downloaded: DownloadedState = DownloadedState(),
    val pendingDeletion: DeletionRequest? = null,
) {
    val isSearching: Boolean get() = query.isNotBlank()

    /** Back should step out of the search or folder before leaving the screen. */
    val canNavigateUp: Boolean get() = tab == RegionsTab.Browse && (isSearching || breadcrumb.isNotEmpty())
}
