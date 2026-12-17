package dev.neoworks.pathways.tools.regionbuilder.search

import com.graphhopper.reader.ReaderElement
import com.graphhopper.reader.ReaderNode
import com.graphhopper.reader.ReaderWay
import com.graphhopper.reader.osm.OSMFileHeader
import com.graphhopper.reader.osm.OSMInputFile
import com.graphhopper.reader.osm.SkipOptions
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import kotlinx.datetime.LocalDate
import java.io.File
import java.io.IOException
import javax.xml.stream.XMLStreamException

/** Which kinds of OSM elements a pass over the file wants. Skipped kinds are not even decoded (PBF only). */
internal enum class OsmElements(val skipNodes: Boolean, val skipWays: Boolean) {
    WaysOnly(skipNodes = true, skipWays = false),
    NodesOnly(skipNodes = false, skipWays = true),
}

/** A sequential reader of an OSM extract (`.osm.pbf` or `.osm`), using GraphHopper's reader. */
internal object OsmFile {
    /** Calls [onNode] or [onWay] in file order; relations are always skipped. */
    fun read(file: File, elements: OsmElements, onNode: (ReaderNode) -> Unit = {}, onWay: (ReaderWay) -> Unit = {}) {
        withInput(file, SkipOptions(elements.skipNodes, elements.skipWays, true)) { input ->
            while (true) {
                when (val element = input.getNext() ?: return@withInput) {
                    is ReaderNode -> onNode(element)
                    is ReaderWay -> onWay(element)
                }
            }
        }
    }

    /** The date of the data, from the header's timestamp; null if the file has none (or a 1970 placeholder). */
    fun dataDate(file: File): LocalDate? {
        var timestamp: String? = null
        withInput(file, SkipOptions(true, true, true)) { input ->
            val element: ReaderElement? = input.getNext()
            if (element is OSMFileHeader) timestamp = element.getTag("timestamp")
        }
        return timestamp?.take(DATE_LENGTH)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }?.takeIf { it.year >= MIN_PLAUSIBLE_YEAR }
    }

    /** The smallest box around all nodes, or null if there are none. */
    fun bounds(file: File): BoundingBox? {
        val tracker = BoundsTracker()
        read(file, OsmElements.NodesOnly, onNode = { tracker.include(it.lat, it.lon) })
        return tracker.toBoundingBox()
    }

    private fun withInput(file: File, skip: SkipOptions, block: (OSMInputFile) -> Unit) {
        try {
            val input = OSMInputFile(file).setWorkerThreads(READER_THREADS).setSkipOptions(skip).open()
            try {
                block(input)
            } finally {
                input.close()
            }
        } catch (error: IOException) {
            throw BuildFailure("Cannot read ${file.path}: ${error.message}", error)
        } catch (error: XMLStreamException) {
            throw BuildFailure("${file.path} is not a valid OSM file: ${error.message}", error)
        }
    }

    private const val READER_THREADS = 2
    private const val DATE_LENGTH = 10
    private const val MIN_PLAUSIBLE_YEAR = 2000
}

/** Accumulates the extent of a set of coordinates. */
internal class BoundsTracker {
    private var west = Double.MAX_VALUE
    private var south = Double.MAX_VALUE
    private var east = -Double.MAX_VALUE
    private var north = -Double.MAX_VALUE

    fun include(latitude: Double, longitude: Double) {
        west = minOf(west, longitude)
        east = maxOf(east, longitude)
        south = minOf(south, latitude)
        north = maxOf(north, latitude)
    }

    fun toBoundingBox(): BoundingBox? = if (west > east) null else BoundingBox(west, south, east, north)
}

/** The element's tags as strings; empty for untagged elements, which are most nodes. */
internal fun ReaderElement.stringTags(): Map<String, String> {
    if (!hasTags()) return emptyMap()
    return tags.entries.associate { (key, value) -> key to value.toString() }
}
