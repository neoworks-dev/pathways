package dev.neoworks.pathways.core.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * A region's stable id: a slash-separated path from the top of the catalog,
 * e.g. `europe/germany/bavaria`. Safe to use as a relative directory name.
 */
@Serializable
@JvmInline
value class RegionId(val value: String) {
    init {
        require(value.matches(PATTERN)) { "invalid region id: '$value'" }
    }

    val parent: RegionId? get() = value.substringBeforeLast('/', "").takeIf { it.isNotEmpty() }?.let(::RegionId)

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("[a-z0-9-]+(/[a-z0-9-]+)*")
    }
}

/**
 * The list of downloadable regions, served as `catalog.json`.
 * The format is specified in docs/REGION_PACKAGES.md.
 */
@Serializable
data class RegionCatalog(val schemaVersion: Int, val generatedAt: kotlin.time.Instant, val regions: List<CatalogRegion>) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}

/**
 * One node of the catalog tree. Grouping nodes (continents, large countries)
 * have no [regionPackage]; leaves and some intermediate nodes have one.
 */
@Serializable
data class CatalogRegion(
    val id: RegionId,
    val name: String,
    @SerialName("bbox") val bounds: BoundingBox,
    @SerialName("package") val regionPackage: RegionPackage? = null,
) {
    val parentId: RegionId? get() = id.parent
}

/** The downloadable data of one region; all files belong to the same [version]. */
@Serializable
data class RegionPackage(
    /** The OSM data date the package was built from. */
    val version: LocalDate,
    val files: List<PackageFile>,
) {
    val sizeBytes: Long get() = files.sumOf { it.sizeBytes }
}

/** One file of a [RegionPackage]. [url] may be relative to the catalog's URL. */
@Serializable
data class PackageFile(val kind: PackageFileKind, val url: String, val sizeBytes: Long, val sha256: String)

@Serializable
enum class PackageFileKind(
    /** The name of the file (or directory, for [Routing]) inside the region's directory. */
    val installedName: String,
) {
    /** Vector tiles, a PMTiles archive. */
    @SerialName("map")
    Map("map.pmtiles"),

    /** Place and address index, an SQLite database with FTS5. */
    @SerialName("search")
    Search("search.sqlite"),

    /** GraphHopper graph, a zip archive extracted into a directory. */
    @SerialName("routing")
    Routing("routing"),
}

/** A region stored on the device. */
data class InstalledRegion(
    val id: RegionId,
    val name: String,
    val bounds: BoundingBox,
    val version: LocalDate,
    val sizeBytes: Long,
    /** Absolute path of the region's directory, which holds the [PackageFileKind] files. */
    val directory: String,
    val kinds: Set<PackageFileKind>,
)

/** Progress of one region's download and installation. */
sealed interface DownloadState {
    data object Queued : DownloadState

    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : DownloadState {
        val fraction: Float get() = if (totalBytes > 0) downloadedBytes.toFloat() / totalBytes else 0f
    }

    /** Checking hashes and unpacking. */
    data object Installing : DownloadState

    data class Failed(val reason: DownloadFailure) : DownloadState
}

enum class DownloadFailure { Network, NotEnoughStorage, Corrupted, Cancelled, Unknown }
