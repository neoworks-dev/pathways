package dev.neoworks.pathways.tools.regionbuilder.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.file
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.catalog.CatalogStep
import dev.neoworks.pathways.tools.regionbuilder.catalog.RegionNames

/** `region-builder catalog`: lists the built packages as catalog.json. */
internal class CatalogCommand : CliktCommand(name = "catalog") {
    private val root by option("--root", metavar = "DIR", help = "The output root the packages were built into (the folder you serve).")
        .file(mustExist = true, canBeFile = false)
        .required()

    private val regions by option("--regions", metavar = "FILE", help = "Names (and optionally extents) for the grouping nodes; see below.")
        .file(mustExist = true, canBeDir = false)

    override fun help(context: Context): String =
        """
        Scans <root> for packages built by `build` (the newest version of each region) and writes <root>/catalog.json, including grouping nodes for the parents of each region id (europe, europe/germany, ...).

        Grouping nodes are named after their id (north-america becomes "North America"). To choose names, pass a regions.json: an array of {"id": "europe/germany", "name": "Germany"} objects; an entry may also carry a "bbox": [west, south, east, north] for a grouping node (default: the union of its children), and a name overrides the one a package was built with.
        """.trimIndent()

    override fun run() {
        try {
            CatalogStep.write(root, regions?.let(RegionNames::load) ?: RegionNames())
        } catch (failure: BuildFailure) {
            throw CliktError(failure.message)
        }
    }
}
