package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

internal class FakeDirectories(override val fileSystem: FileSystem = FakeFileSystem()) : AppDirectories {
    override val regions: Path = "/app/regions".toPath()
    override val downloads: Path = "/app/downloads".toPath()
}

internal object UnconfinedDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
}

internal class FakeInstalledRegions(initial: List<InstalledRegion> = emptyList()) : InstalledRegionRepository {
    val state = MutableStateFlow(initial)
    override val installed = state

    override suspend fun delete(id: RegionId) {
        state.value = state.value.filterNot { it.id == id }
    }
}

internal fun installedRegion(id: String, kinds: Set<PackageFileKind> = setOf(PackageFileKind.Map, PackageFileKind.Search)) =
    InstalledRegion(
        id = RegionId(id),
        name = id.substringAfterLast('/'),
        bounds = BoundingBox(0.0, 0.0, 1.0, 1.0),
        version = LocalDate(2026, 12, 1),
        sizeBytes = 1,
        directory = "/app/regions/$id",
        kinds = kinds,
    )

/** Bundled files held in memory; [reads] counts how often each was read. */
internal class FakeBundledFiles(private val files: Map<String, ByteArray>) : BundledFiles {
    val reads = mutableListOf<String>()

    override suspend fun read(path: String): ByteArray {
        reads += path
        return files[path] ?: throw okio.IOException("missing $path")
    }
}
