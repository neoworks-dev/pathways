package dev.neoworks.pathways.core.database

import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

internal class RoomInstalledRegionStore(private val dao: InstalledRegionDao) : InstalledRegionStore {
    override fun observeAll(): Flow<List<InstalledRegion>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: RegionId): InstalledRegion? = dao.get(id.value)?.toModel()

    override suspend fun upsert(region: InstalledRegion, installedAt: Instant) {
        dao.upsert(region.toEntity(installedAt))
    }

    override suspend fun delete(id: RegionId) {
        dao.delete(id.value)
    }
}
