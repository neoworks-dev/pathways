package dev.neoworks.pathways.core.database

import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * Persistence of the regions installed on this device. This is the only way
 * into the database: its tables and Room types stay private to this module.
 */
interface InstalledRegionStore {
    /** All installed regions, re-emitted whenever one is added, replaced or removed. */
    fun observeAll(): Flow<List<InstalledRegion>>

    suspend fun get(id: RegionId): InstalledRegion?

    /** Adds [region], or replaces the row of the same id (an update to a newer version). */
    suspend fun upsert(region: InstalledRegion, installedAt: Instant)

    suspend fun delete(id: RegionId)
}
