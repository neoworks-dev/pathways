package dev.neoworks.pathways.core.data.installed

import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.data.download.RegionFiles
import dev.neoworks.pathways.core.database.InstalledRegionStore
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class DefaultInstalledRegionRepository(
    private val store: InstalledRegionStore,
    private val files: RegionFiles,
    private val dispatchers: AppDispatchers,
) : InstalledRegionRepository {
    override val installed: Flow<List<InstalledRegion>> = flow {
        // Nobody reads region files before an interrupted install has been rolled back or finished.
        files.ensureRecovered()
        emitAll(store.observeAll().map { regions -> regions.map { it.locatedByCurrentContainer() } })
    }.flowOn(dispatchers.io)

    override suspend fun delete(id: RegionId) {
        withContext(dispatchers.io) {
            // The row goes first: a half-deleted region must not be offered to the map.
            store.delete(id)
            files.remove(id)
        }
    }

    /** The stored path can be stale: iOS moves the app's container when the app is updated. */
    private fun InstalledRegion.locatedByCurrentContainer(): InstalledRegion = copy(directory = files.regionDirectory(id).toString())
}
