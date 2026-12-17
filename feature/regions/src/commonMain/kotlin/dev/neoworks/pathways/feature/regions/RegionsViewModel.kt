package dev.neoworks.pathways.feature.regions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.neoworks.pathways.core.data.CatalogException
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.data.RegionCatalogRepository
import dev.neoworks.pathways.core.data.RegionDownloader
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class RegionsViewModel(
    private val catalogRepository: RegionCatalogRepository,
    private val installedRepository: InstalledRegionRepository,
    private val downloader: RegionDownloader,
) : ViewModel(),
    RegionsActions {
    private val local = MutableStateFlow(LocalState())

    // The tree is rebuilt only when the catalog changes, not on every download progress tick.
    private val tree = catalogRepository.catalog.map { catalog -> catalog?.let { CatalogTree(it.regions) } }

    val uiState: StateFlow<RegionsUiState> = combine(
        tree,
        installedRepository.installed,
        downloader.downloads,
        local,
        ::buildRegionsUiState,
    )
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RegionsUiState())

    init {
        refresh()
    }

    override fun selectTab(tab: RegionsTab) = local.update { it.copy(tab = tab) }

    override fun changeQuery(query: String) = local.update { it.copy(query = query) }

    override fun openFolder(id: RegionId?) = local.update { it.copy(folder = id, query = "") }

    override fun navigateUp() {
        val state = uiState.value
        when {
            state.isSearching -> local.update { it.copy(query = "") }
            else -> local.update { it.copy(folder = state.breadcrumb.getOrNull(state.breadcrumb.size - 2)?.id) }
        }
    }

    override fun refresh() {
        if (local.value.refresh is RefreshState.Running) return
        local.update { it.copy(refresh = RefreshState.Running) }
        viewModelScope.launch {
            val outcome = catalogRepository.refresh().fold(
                onSuccess = { RefreshState.Idle },
                onFailure = { RefreshState.Failed(it.toProblem()) },
            )
            local.update { it.copy(refresh = outcome) }
        }
    }

    override fun download(id: RegionId) {
        viewModelScope.launch {
            // Starts from the newest catalog, so an update downloads the newest version.
            val region = catalogRepository.catalog.first()?.regions?.firstOrNull { it.id == id } ?: return@launch
            downloader.download(region)
        }
    }

    override fun cancelDownload(id: RegionId) = downloader.cancel(id)

    override fun requestDeletion(id: RegionId) = local.update { it.copy(pendingDeletion = id) }

    override fun dismissDeletion() = local.update { it.copy(pendingDeletion = null) }

    override fun confirmDeletion() {
        val id = local.value.pendingDeletion ?: return
        local.update { it.copy(pendingDeletion = null) }
        viewModelScope.launch { installedRepository.delete(id) }
    }

    private fun Throwable.toProblem(): CatalogProblem = when (this) {
        is CatalogException.UnsupportedSchema -> CatalogProblem.AppTooOld
        is CatalogException.Malformed -> CatalogProblem.Invalid
        else -> CatalogProblem.Offline
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
