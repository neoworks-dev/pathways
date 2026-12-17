package dev.neoworks.pathways.tools.regionbuilder.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.file
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.map.MapTilesOptions
import dev.neoworks.pathways.tools.regionbuilder.pack.BuildSpec
import dev.neoworks.pathways.tools.regionbuilder.pack.BuildStep
import dev.neoworks.pathways.tools.regionbuilder.pack.PackageBuilder

/** `region-builder build`: makes one region's package. */
internal class BuildCommand : CliktCommand(name = "build") {
    private val pbf by option("--pbf", metavar = "FILE", help = "The OpenStreetMap extract (.osm.pbf), e.g. from download.geofabrik.de.")
        .file(mustExist = true, canBeDir = false, mustBeReadable = true)
        .required()

    private val id by option(
        "--id",
        metavar = "REGION-ID",
        help = "The region's id: lowercase path segments such as europe/germany/bremen.",
    )
        .regionId()
        .required()

    private val name by option("--name", help = "The name shown in the app, e.g. Bremen.").required()

    private val out by option("--out", metavar = "DIR", help = "Output root. The package goes to <DIR>/<id>/<version>/; serve this folder.")
        .file(canBeFile = false)
        .required()

    private val work by option(
        "--work",
        metavar = "DIR",
        help = "Working directory for downloads and scratch files (can grow to several GB).",
    )
        .file(canBeFile = false)
        .default(java.io.File("work"), defaultForHelp = "./work")

    private val version by option("--version", metavar = "YYYY-MM-DD", help = "The package version. Default: the date of the OSM data.")
        .localDate()

    private val bbox by option(
        "--bbox",
        metavar = "W,S,E,N",
        help = "The region's extent in degrees. Default: the box around the extract's nodes.",
    )
        .boundingBox()

    private val steps by option(
        "--steps",
        metavar = "LIST",
        help = "Build only some parts: any of map,search,routing, comma separated. Default: all.",
    )
        .buildSteps()
        .default(BuildStep.entries.toSet(), defaultForHelp = "map,search,routing")

    private val planetilerHeap by option(
        "--planetiler-heap",
        metavar = "SIZE",
        help = "Java heap for Planetiler: about the extract's size, at least 2g.",
    )
        .default("4g")

    private val planetilerJar by option(
        "--planetiler-jar",
        metavar = "FILE",
        help = "Use this Planetiler jar (needs Java 21) instead of downloading the pinned release.",
    )
        .file(mustExist = true, canBeDir = false)

    private val noDownload by option(
        "--no-download",
        help = "Do not download Planetiler's source data (water polygons, Natural Earth); fail if it is missing.",
    )
        .flag()

    override fun help(context: Context): String =
        """
        Builds the package of one region: map.pmtiles, search.sqlite and routing.zip, plus a region.json describing them.

        The first build downloads Planetiler (90 MB) and the global datasets it needs (about 1.4 GB) into the work directory; later builds reuse them. The routing graph is built in this process: give it memory with JAVA_OPTS (default -Xmx6g), about 1 GB per 100 MB of extract.
        """.trimIndent()

    override fun run() {
        val spec = BuildSpec(
            osmFile = pbf,
            id = id,
            name = name,
            outputRoot = out,
            workDirectory = work,
            version = version,
            bounds = bbox,
            steps = steps,
            mapOptions = MapTilesOptions(work, planetilerHeap, download = !noDownload, planetilerJar = planetilerJar),
        )
        try {
            PackageBuilder(spec).build()
        } catch (failure: BuildFailure) {
            throw CliktError(failure.message)
        }
    }
}
