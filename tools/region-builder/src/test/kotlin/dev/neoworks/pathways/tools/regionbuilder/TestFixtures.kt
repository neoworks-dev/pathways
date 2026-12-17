package dev.neoworks.pathways.tools.regionbuilder

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files

internal fun temporaryDirectory(prefix: String = "region-builder-test"): File =
    Files.createTempDirectory(prefix).toFile().also { it.deleteOnExit() }

/** The rows `TinyRegion.write` puts in its OSM file, for assertions. */
internal object TinyRegion {
    const val CITY = "Teststadt"
    const val CAFE = "Café Zentral"
    const val STREET = "Row 1 Street"
    const val HOUSE_ADDRESS = "Row 1 Street 12"
    const val SOUTH = 53.070
    const val WEST = 8.800
    private const val SIZE = 6
    private const val LATITUDE_STEP = 0.002
    private const val LONGITUDE_STEP = 0.003

    fun latitude(row: Int) = Math.round((SOUTH + row * LATITUDE_STEP) * 1e6) / 1e6

    fun longitude(column: Int) = Math.round((WEST + column * LONGITUDE_STEP) * 1e6) / 1e6

    /** A 6 by 6 street grid with a city node, a café, an addressed house and a diagonal footpath. */
    fun write(file: File) {
        file.writeText(
            buildString {
                appendLine("<?xml version='1.0' encoding='UTF-8'?>")
                appendLine("<osm version='0.6'>")
                for (row in 0 until SIZE) {
                    for (column in 0 until SIZE) {
                        appendLine("<node id='${nodeId(row, column)}' version='1' lat='${latitude(row)}' lon='${longitude(column)}'/>")
                    }
                }
                node(1001, latitude(2), longitude(2) + 0.0004, "place" to "city", "name" to CITY)
                node(1002, latitude(2), longitude(3) + 0.0004, "amenity" to "cafe", "name" to CAFE)
                node(1003, latitude(1), longitude(4), "addr:street" to STREET, "addr:housenumber" to "12")
                for (row in 0 until SIZE) {
                    way(
                        100 + row,
                        "highway" to "residential",
                        "name" to "Row $row Street",
                        nodes = (0 until SIZE).map {
                            nodeId(row, it)
                        },
                    )
                }
                for (column in 0 until SIZE) {
                    way(
                        200 + column,
                        "highway" to "residential",
                        "name" to "Column $column Street",
                        nodes = (
                            0 until
                                SIZE
                            ).map { nodeId(it, column) },
                    )
                }
                way(300, "highway" to "footway", "name" to "Diagonal Path", nodes = (0 until SIZE).map { nodeId(it, it) })
                appendLine("</osm>")
            },
        )
    }

    private fun nodeId(row: Int, column: Int) = row * SIZE + column + 1

    private fun StringBuilder.node(id: Int, latitude: Double, longitude: Double, vararg tags: Pair<String, String>) {
        appendLine("<node id='$id' version='1' lat='$latitude' lon='$longitude'>")
        tags.forEach { (key, value) -> appendLine("<tag k='$key' v='$value'/>") }
        appendLine("</node>")
    }

    private fun StringBuilder.way(id: Int, vararg tags: Pair<String, String>, nodes: List<Int>) {
        appendLine("<way id='$id' version='1'>")
        nodes.forEach { appendLine("<nd ref='$it'/>") }
        tags.forEach { (key, value) -> appendLine("<tag k='$key' v='$value'/>") }
        appendLine("</way>")
    }
}

/** A valid 127-byte PMTiles v3 header (and nothing after it) for tests that need a map file but not a map. */
internal fun fakePmtiles(file: File, west: Double, south: Double, east: Double, north: Double) {
    val header = ByteBuffer.allocate(127).order(ByteOrder.LITTLE_ENDIAN)
    header.put("PMTiles".toByteArray(Charsets.US_ASCII))
    header.put(7, 3)
    header.put(100, 0)
    header.put(101, 14)
    header.putInt(102, (west * 1e7).toInt())
    header.putInt(106, (south * 1e7).toInt())
    header.putInt(110, (east * 1e7).toInt())
    header.putInt(114, (north * 1e7).toInt())
    file.writeBytes(header.array())
}
