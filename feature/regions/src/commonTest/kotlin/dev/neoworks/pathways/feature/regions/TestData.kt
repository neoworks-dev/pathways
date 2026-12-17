package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.data.RegionCatalogRepository
import dev.neoworks.pathways.core.data.RegionDownloader
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFile
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.model.RegionPackage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

val bounds = BoundingBox(0.0, 0.0, 1.0, 1.0)

fun group(id: String, name: String) = CatalogRegion(RegionId(id), name, bounds)

fun downloadable(id: String, name: String, version: LocalDate = LocalDate(2026, 12, 1), sizeBytes: Long = 1_000_000) = CatalogRegion(
    id = RegionId(id),
    name = name,
    bounds = bounds,
    regionPackage = RegionPackage(
        version,
        listOf(PackageFile(PackageFileKind.Map, "https://example.org/$id/map.pmtiles", sizeBytes, "00")),
    ),
)

fun catalogOf(vararg regions: CatalogRegion) = RegionCatalog(1, Instant.fromEpochMilliseconds(0), regions.toList())

fun installedRegion(id: String, name: String, version: LocalDate = LocalDate(2026, 12, 1), sizeBytes: Long = 1_000_000) = InstalledRegion(
    id = RegionId(id),
    name = name,
    bounds = bounds,
    version = version,
    sizeBytes = sizeBytes,
    directory = "/regions/$id",
    kinds = setOf(PackageFileKind.Map),
)

/** Europe > Germany > (Bremen, Hamburg), Europe > Andorra, Africa > Morocco, plus Germany itself downloadable. */
val sampleCatalog = catalogOf(
    group("europe", "Europe"),
    downloadable("europe/germany", "Germany", sizeBytes = 4_000_000_000),
    downloadable("europe/germany/bremen", "Bremen", sizeBytes = 41_234_567),
    downloadable("europe/germany/hamburg", "Hamburg", sizeBytes = 78_000_000),
    downloadable("europe/andorra", "Andorra", sizeBytes = 5_000_000),
    group("africa", "Africa"),
    downloadable("africa/morocco", "Morocco", sizeBytes = 300_000_000),
)

class FakeCatalogRepository(initial: RegionCatalog? = null) : RegionCatalogRepository {
    val current = MutableStateFlow(initial)
    override val catalog: Flow<RegionCatalog?> = current

    /** What the next [refresh] does: publishes this catalog, or fails with the exception when set. */
    var refreshResult: Result<RegionCatalog?> = Result.success(initial)
    var refreshCalls = 0

    override suspend fun refresh(): Result<Unit> {
        refreshCalls++
        return refreshResult.map { current.value = it }
    }
}

class FakeInstalledRepository(initial: List<InstalledRegion> = emptyList()) : InstalledRegionRepository {
    val current = MutableStateFlow(initial)
    override val installed: Flow<List<InstalledRegion>> = current
    val deleted = mutableListOf<RegionId>()

    override suspend fun delete(id: RegionId) {
        deleted += id
        current.update { regions -> regions.filterNot { it.id == id } }
    }
}

class FakeDownloader : RegionDownloader {
    val states = MutableStateFlow<Map<RegionId, DownloadState>>(emptyMap())
    override val downloads: Flow<Map<RegionId, DownloadState>> = states
    val started = mutableListOf<CatalogRegion>()
    val cancelled = mutableListOf<RegionId>()

    override fun download(region: CatalogRegion) {
        started += region
    }

    override fun cancel(id: RegionId) {
        cancelled += id
    }
}
