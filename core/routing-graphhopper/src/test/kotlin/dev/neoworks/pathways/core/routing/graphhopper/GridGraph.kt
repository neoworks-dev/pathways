package dev.neoworks.pathways.core.routing.graphhopper

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.datetime.LocalDate
import java.io.File
import java.nio.file.Files

/**
 * A synthetic 6 by 6 street grid near Bremen with a footpath along its diagonal, imported once into a
 * real routing graph. It is small enough to import in a few seconds yet goes through exactly the code
 * path of a real region.
 */
internal object GridGraph {
    private const val SIZE = 6
    private const val SOUTH = 53.070
    private const val WEST = 8.800
    private const val LATITUDE_STEP = 0.002
    private const val LONGITUDE_STEP = 0.003
    private const val COORDINATE_SCALE = 1_000_000.0

    /** The region's directory: contains `routing/`. */
    val regionDirectory: File by lazy { buildRegionDirectory() }

    /** The grid node at [row], [column], rounded to the precision GraphHopper stores, so it is never "outside" the graph. */
    fun point(row: Int, column: Int) = GeoPoint(round(SOUTH + row * LATITUDE_STEP), round(WEST + column * LONGITUDE_STEP))

    private fun round(degrees: Double) = Math.round(degrees * COORDINATE_SCALE) / COORDINATE_SCALE

    fun region(
        id: String = "test/grid",
        bounds: BoundingBox = BoundingBox(8.7, 53.0, 8.9, 53.2),
        directory: File = regionDirectory,
        kinds: Set<PackageFileKind> = setOf(PackageFileKind.Routing),
    ) = InstalledRegion(
        id = RegionId(id),
        name = id,
        bounds = bounds,
        version = LocalDate(2026, 12, 1),
        sizeBytes = 0,
        directory = directory.absolutePath,
        kinds = kinds,
    )

    private fun buildRegionDirectory(): File {
        val directory = Files.createTempDirectory("pathways-grid").toFile()
        directory.deleteOnExit()
        val osmFile = File(directory, "grid.osm").apply { writeText(osmXml()) }
        PathwaysGraphHopper.importOsm(osmFile, File(directory, "routing"), minNetworkSize = 1)
        return directory
    }

    private fun nodeId(row: Int, column: Int) = row * SIZE + column + 1

    private fun osmXml(): String = buildString {
        appendLine("<?xml version='1.0' encoding='UTF-8'?>")
        appendLine("<osm version='0.6'>")
        for (row in 0 until SIZE) {
            for (column in 0 until SIZE) {
                val point = point(row, column)
                appendLine("<node id='${nodeId(row, column)}' version='1' lat='${point.latitude}' lon='${point.longitude}'/>")
            }
        }
        for (row in 0 until SIZE) {
            way(id = 100 + row, name = "Row $row Street", highway = "residential", nodes = (0 until SIZE).map { nodeId(row, it) })
        }
        for (column in 0 until SIZE) {
            way(
                id = 200 + column,
                name = "Column $column Street",
                highway = "residential",
                nodes = (0 until SIZE).map {
                    nodeId(it, column)
                },
            )
        }
        way(id = 300, name = "Diagonal Path", highway = "footway", nodes = (0 until SIZE).map { nodeId(it, it) })
        appendLine("</osm>")
    }

    private fun StringBuilder.way(id: Int, name: String, highway: String, nodes: List<Int>) {
        appendLine("<way id='$id' version='1'>")
        nodes.forEach { appendLine("<nd ref='$it'/>") }
        appendLine("<tag k='highway' v='$highway'/>")
        appendLine("<tag k='name' v='$name'/>")
        appendLine("</way>")
    }
}
