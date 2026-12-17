package dev.neoworks.pathways.core.data.testing

import dev.neoworks.pathways.core.common.AppConfig
import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.database.InstalledRegionStore
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.time.Instant

const val CATALOG_URL = "https://maps.example.org/pathways/catalog.json"

val testConfig = AppConfig(catalogUrl = CATALOG_URL)

class FakeAppDirectories(override val fileSystem: FileSystem = FakeFileSystem()) : AppDirectories {
    override val regions: Path = "/data/regions".toPath()
    override val downloads: Path = "/data/downloads".toPath()
}

class TestDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

class FakeInstalledRegionStore : InstalledRegionStore {
    private val regions = MutableStateFlow<Map<RegionId, InstalledRegion>>(emptyMap())

    val ids: Set<RegionId> get() = regions.value.keys

    override fun observeAll(): Flow<List<InstalledRegion>> = regions.map { it.values.toList() }

    override suspend fun get(id: RegionId): InstalledRegion? = regions.value[id]

    override suspend fun upsert(region: InstalledRegion, installedAt: Instant) {
        regions.update { it + (region.id to region) }
    }

    override suspend fun delete(id: RegionId) {
        regions.update { it - id }
    }
}
