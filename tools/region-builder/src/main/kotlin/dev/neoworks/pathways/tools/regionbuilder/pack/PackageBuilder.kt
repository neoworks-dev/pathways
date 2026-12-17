package dev.neoworks.pathways.tools.regionbuilder.pack

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.PackageFile
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.model.RegionPackage
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.ensureDirectory
import dev.neoworks.pathways.tools.regionbuilder.map.MapTilesOptions
import dev.neoworks.pathways.tools.regionbuilder.map.MapTilesStep
import dev.neoworks.pathways.tools.regionbuilder.map.PmtilesHeader
import dev.neoworks.pathways.tools.regionbuilder.readableSize
import dev.neoworks.pathways.tools.regionbuilder.routing.RoutingStep
import dev.neoworks.pathways.tools.regionbuilder.search.OsmFile
import dev.neoworks.pathways.tools.regionbuilder.search.SearchIndexStep
import dev.neoworks.pathways.tools.regionbuilder.sha256
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

/** The three parts of a package that can be built, and rebuilt, separately. */
internal enum class BuildStep { Map, Search, Routing }

/** Everything `build` is told. */
internal data class BuildSpec(
    val osmFile: File,
    val id: RegionId,
    val name: String,
    val outputRoot: File,
    val workDirectory: File,
    /** The package version; defaults to the date of the OSM data. */
    val version: LocalDate?,
    /** The region's extent; defaults to the box around the extract's nodes. */
    val bounds: BoundingBox?,
    val steps: Set<BuildStep>,
    val mapOptions: MapTilesOptions,
)

/** Builds one region package and writes its descriptor (`region.json`) next to the files. */
internal class PackageBuilder(private val spec: BuildSpec) {
    fun build(): CatalogRegion {
        val version = spec.version ?: OsmFile.dataDate(spec.osmFile) ?: modificationDate(spec.osmFile)
        val directory = PackageLayout.directory(spec.outputRoot, spec.id, version).ensureDirectory()
        BuilderLog.info("Building ${spec.id} ${spec.name} (data from $version) into ${directory.path}")

        if (BuildStep.Map in spec.steps) {
            BuilderLog.step("Map tiles")
            BuilderLog.timed("Map tiles") { MapTilesStep(spec.mapOptions).build(spec.osmFile, file(directory, PackageFileKind.Map)) }
            val header = PmtilesHeader.read(file(directory, PackageFileKind.Map))
            BuilderLog.info("  PMTiles v${header.version}, zoom ${header.minZoom}-${header.maxZoom}, bounds ${header.bounds}")
        }
        var nodeBounds: BoundingBox? = null
        if (BuildStep.Search in spec.steps) {
            BuilderLog.step("Search index")
            nodeBounds =
                BuilderLog.timed("Search index") {
                    SearchIndexStep.build(spec.osmFile, spec.id, version, file(directory, PackageFileKind.Search))
                }
        }
        if (BuildStep.Routing in spec.steps) {
            BuilderLog.step("Routing graph")
            val scratch = File(spec.workDirectory, "graphs/${spec.id.value}")
            BuilderLog.timed("Routing graph") { RoutingStep.build(spec.osmFile, scratch, file(directory, PackageFileKind.Routing)) }
        }

        BuilderLog.step("Package descriptor")
        val region = describe(version, directory, spec.bounds ?: extent(directory, nodeBounds))
        File(directory, PackageLayout.DESCRIPTOR_NAME).writeText(BuilderJson.encodeToString(region) + "\n")
        region.regionPackage?.files?.forEach { BuilderLog.info("  ${it.url}: ${it.sizeBytes.readableSize()}") }
        return region
    }

    /**
     * The region's extent when `--bbox` is not given: the bounds Planetiler took from the extract's header,
     * which follow the region's border. The box around all nodes is wider, as extracts include whole
     * ways that cross the border, so it is only the fallback.
     */
    private fun extent(directory: File, nodeBounds: BoundingBox?): BoundingBox {
        val map = file(directory, PackageFileKind.Map)
        val fromTiles = if (map.isFile) PmtilesHeader.read(map).bounds else null
        return fromTiles ?: nodeBounds ?: OsmFile.bounds(spec.osmFile) ?: throw BuildFailure("The extract contains no nodes")
    }

    private fun describe(version: LocalDate, directory: File, bounds: BoundingBox): CatalogRegion {
        val files = PackageLayout.KINDS.map { kind ->
            val file = file(directory, kind)
            if (!file.isFile) {
                throw BuildFailure("${file.path} is missing. Build all parts at least once (do not restrict --steps on the first run).")
            }
            PackageFile(kind, PackageLayout.relativeUrl(spec.id, version, kind), file.length(), file.sha256())
        }
        return CatalogRegion(spec.id, spec.name, bounds, RegionPackage(version, files))
    }

    private fun file(directory: File, kind: PackageFileKind) = File(directory, PackageLayout.fileName(kind))

    private fun modificationDate(file: File): LocalDate {
        val date = Instant.ofEpochMilli(file.lastModified()).atZone(ZoneOffset.UTC).toLocalDate()
        return LocalDate(date.year, date.monthValue, date.dayOfMonth)
    }
}
