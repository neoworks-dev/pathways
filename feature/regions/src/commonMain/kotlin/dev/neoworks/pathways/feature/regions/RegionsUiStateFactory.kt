package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RegionId

/** What the user has done on the screen: the part of the state that no repository knows. */
internal data class LocalState(
    val tab: RegionsTab = RegionsTab.Browse,
    val query: String = "",
    val folder: RegionId? = null,
    val refresh: RefreshState = RefreshState.Idle,
    val pendingDeletion: RegionId? = null,
)

internal sealed interface RefreshState {
    data object Idle : RefreshState

    data object Running : RefreshState

    data class Failed(val problem: CatalogProblem) : RefreshState
}

private const val PATH_SEPARATOR = " › "

/** Combines the catalog, the device's regions, the running downloads and the user's navigation into what the screen shows. */
internal fun buildRegionsUiState(
    tree: CatalogTree?,
    installed: List<InstalledRegion>,
    downloads: Map<RegionId, DownloadState>,
    local: LocalState,
): RegionsUiState {
    val statuses = StatusResolver(tree, installed, downloads)
    val folder = local.folder?.takeIf { tree?.get(it) != null }
    return RegionsUiState(
        tab = local.tab,
        query = local.query,
        catalog = catalogStatus(tree, local.refresh),
        isRefreshing = local.refresh is RefreshState.Running,
        staleCatalogProblem = (local.refresh as? RefreshState.Failed)?.problem?.takeIf { tree != null },
        breadcrumb = if (tree == null ||
            folder == null
        ) {
            emptyList()
        } else {
            (tree.ancestorsOf(folder) + checkNotNull(tree[folder])).map { Crumb(it.id, it.name) }
        },
        browseRows = if (tree == null) emptyList() else browseRows(tree, statuses, local.query, folder),
        downloaded = downloadedState(tree, installed, downloads, statuses),
        pendingDeletion = installed.firstOrNull { it.id == local.pendingDeletion }?.let { DeletionRequest(it.id, it.name, it.sizeBytes) },
    )
}

private fun catalogStatus(tree: CatalogTree?, refresh: RefreshState): CatalogStatus = when {
    tree != null -> CatalogStatus.Ready
    refresh is RefreshState.Failed -> CatalogStatus.Unavailable(refresh.problem)
    else -> CatalogStatus.Loading
}

private fun browseRows(tree: CatalogTree, statuses: StatusResolver, query: String, folder: RegionId?): List<BrowseRow> {
    if (query.isNotBlank()) {
        return tree.search(query).map { region ->
            browseRow(tree, statuses, region, path = tree.ancestorsOf(region.id).joinToString(PATH_SEPARATOR) { it.name }.ifEmpty { null })
        }
    }
    return tree.childrenOf(folder).map { browseRow(tree, statuses, it, path = null) }
}

private fun browseRow(tree: CatalogTree, statuses: StatusResolver, region: CatalogRegion, path: String?) = BrowseRow(
    id = region.id,
    name = region.name,
    path = path,
    childCount = tree.childCount(region.id),
    sizeBytes = region.regionPackage?.sizeBytes,
    status = statuses.of(region.id),
)

private fun downloadedState(
    tree: CatalogTree?,
    installed: List<InstalledRegion>,
    downloads: Map<RegionId, DownloadState>,
    statuses: StatusResolver,
): DownloadedState {
    val installedIds = installed.map { it.id }.toSet()
    return DownloadedState(
        installed = installed.sortedBy { it.name.lowercase() }.map { region ->
            InstalledRow(region.id, region.name, region.sizeBytes, region.version, statuses.of(region.id))
        },
        inProgress = downloads.keys.filter { it !in installedIds }.map { id ->
            val catalogRegion = tree?.get(id)
            BrowseRow(
                id = id,
                name = catalogRegion?.name ?: id.value.substringAfterLast('/'),
                path = null,
                childCount = 0,
                sizeBytes = catalogRegion?.regionPackage?.sizeBytes,
                status = statuses.of(id),
            )
        }.sortedBy { it.name.lowercase() },
        totalBytes = installed.sumOf { it.sizeBytes },
    )
}

/** Decides a region's [RegionStatus] from its download, its installed version and the catalog's version. */
private class StatusResolver(
    private val tree: CatalogTree?,
    installed: List<InstalledRegion>,
    private val downloads: Map<RegionId, DownloadState>,
) {
    private val installedById = installed.associateBy { it.id }

    fun of(id: RegionId): RegionStatus {
        downloads[id]?.let { return it.toStatus() }
        val catalogPackage = tree?.get(id)?.regionPackage
        val installed = installedById[id]
        return when {
            installed == null -> if (catalogPackage == null) RegionStatus.NotDownloadable else RegionStatus.Available
            catalogPackage != null && installed.version < catalogPackage.version ->
                RegionStatus.UpdateAvailable(installedVersion = installed.version, newVersion = catalogPackage.version)
            else -> RegionStatus.Installed
        }
    }

    private fun DownloadState.toStatus(): RegionStatus = when (this) {
        DownloadState.Queued -> RegionStatus.Queued
        is DownloadState.Downloading -> RegionStatus.Downloading(downloadedBytes, totalBytes)
        DownloadState.Installing -> RegionStatus.Installing
        is DownloadState.Failed -> RegionStatus.Failed(reason)
    }
}
