package dev.neoworks.pathways.tools.regionbuilder.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context

/** The `region-builder` command: only a home for the subcommands `build` and `catalog`. */
internal class RegionBuilderCommand : CliktCommand(name = "region-builder") {
    override val printHelpOnEmptyArgs = true

    override fun help(context: Context): String =
        """
        Builds Pathways region packages from OpenStreetMap extracts.

        A package is three files: map tiles (PMTiles), a search index (SQLite) and a routing graph (GraphHopper). `build` makes the package of one region; `catalog` lists the packages found in a folder as catalog.json, which the app downloads. Serve the folder with any static web server.
        """.trimIndent()

    override fun helpEpilog(context: Context): String =
        "Example: region-builder build --pbf bremen-latest.osm.pbf --id europe/germany/bremen --name Bremen --out site " +
            "&& region-builder catalog --root site. See tools/region-builder/README.md."

    override fun run() = Unit
}
