package dev.neoworks.pathways.tools.regionbuilder.pack

import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import java.io.File

/** Where the files of a built package live, relative to the output root: `<region id>/<version>/<file>`. */
internal object PackageLayout {
    /** The file inside a package directory that describes the package; the catalog is assembled from these. */
    const val DESCRIPTOR_NAME = "region.json"

    /** The kinds a complete package has, in catalog order. */
    val KINDS = listOf(PackageFileKind.Map, PackageFileKind.Search, PackageFileKind.Routing)

    /** The name a kind's file has in a package (the app unpacks `routing.zip` into a `routing/` directory). */
    fun fileName(kind: PackageFileKind): String = when (kind) {
        PackageFileKind.Map -> "map.pmtiles"
        PackageFileKind.Search -> "search.sqlite"
        PackageFileKind.Routing -> "routing.zip"
    }

    fun directory(outputRoot: File, id: RegionId, version: LocalDate): File = File(outputRoot, relativeDirectory(id, version))

    /** Forward-slash path usable in a catalog URL. */
    fun relativeUrl(id: RegionId, version: LocalDate, kind: PackageFileKind): String = "${relativeDirectory(id, version)}/${fileName(kind)}"

    private fun relativeDirectory(id: RegionId, version: LocalDate) = "${id.value}/$version"
}

/** The JSON settings for everything the builder writes: readable, and tolerant of fields from newer builders. */
internal val BuilderJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
}
