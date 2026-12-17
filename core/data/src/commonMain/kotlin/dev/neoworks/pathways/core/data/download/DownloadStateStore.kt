package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The state of every download in this process. The code that runs a download
 * (a coroutine on iOS, a WorkManager worker on Android) writes it; the
 * [dev.neoworks.pathways.core.data.RegionDownloader] publishes it.
 */
internal class DownloadStateStore {
    private val mutableStates = MutableStateFlow<Map<RegionId, DownloadState>>(emptyMap())
    val states: StateFlow<Map<RegionId, DownloadState>> = mutableStates.asStateFlow()

    fun set(id: RegionId, state: DownloadState) {
        mutableStates.update { it + (id to state) }
    }

    fun clear(id: RegionId) {
        mutableStates.update { it - id }
    }
}
