package dev.neoworks.pathways.tools.regionbuilder.catalog

import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.pack.BuilderJson
import java.io.File
import kotlin.time.Clock

/** Writes `catalog.json` for the packages below a root directory. */
internal object CatalogStep {
    const val FILE_NAME = "catalog.json"

    /** Scans [root], assembles the catalog and writes it to `<root>/catalog.json`. */
    fun write(root: File, names: RegionNames): RegionCatalog {
        BuilderLog.info("Packages found:")
        val catalog = CatalogAssembler.assemble(PackageScanner.scan(root), names, Clock.System.now())
        val file = File(root, FILE_NAME)
        file.writeText(BuilderJson.encodeToString(RegionCatalog.serializer(), catalog) + "\n")
        BuilderLog.info("Wrote ${file.path} with ${catalog.regions.size} regions")
        return catalog
    }
}
