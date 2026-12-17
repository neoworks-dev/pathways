package dev.neoworks.pathways.tools.regionbuilder.search

import com.graphhopper.reader.ReaderNode
import com.graphhopper.reader.ReaderWay
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import java.io.File

/** What reading an extract yields: the rows of the search index plus its extent. */
internal class SearchExtraction(
    val rows: List<SearchRow>,
    /** Smallest box around all nodes of the extract; null if it has none. */
    val bounds: BoundingBox?,
)

/**
 * Reads places, streets and addresses out of an OSM extract.
 *
 * Two passes: ways first, to learn which nodes are needed to locate them, then nodes, remembering only
 * those coordinates. Memory use grows with the number of named ways and addresses, not with the number
 * of nodes: a 20 MB extract (Bremen) needs well under 1 GB, a country about 8 GB.
 */
internal class SearchExtractor(private val osmFile: File) {
    private val coordinates = NodeCoordinates()
    private val wayCandidates = ArrayList<WayCandidate>()
    private val nodeCandidates = ArrayList<Candidate>()
    private val bounds = BoundsTracker()

    fun extract(): SearchExtraction {
        BuilderLog.info("Search index, pass 1: ways")
        OsmFile.read(osmFile, OsmElements.WaysOnly, onWay = ::collectWay)
        coordinates.freeze()
        BuilderLog.info("  ${wayCandidates.size} ways of interest")

        BuilderLog.info("Search index, pass 2: nodes")
        OsmFile.read(osmFile, OsmElements.NodesOnly, onNode = ::collectNode)
        BuilderLog.info("  ${nodeCandidates.size} nodes of interest")

        val candidates = nodeCandidates + wayCandidates.mapNotNull { it.locate(coordinates) }
        val settlements = candidates.filter { it.isLocalitySource }.map { Settlement(checkNotNull(it.name), it.point) }
        val rows = RowBuilder(SettlementIndex(settlements)).build(candidates)
        BuilderLog.info("  ${rows.size} search rows")
        return SearchExtraction(rows, bounds.toBoundingBox())
    }

    private fun collectWay(way: ReaderWay) {
        val tags = way.stringTags()
        val nodes = way.nodes
        if (tags.isEmpty() || nodes.isEmpty) return
        val candidate = Candidate.of("w${way.id}", tags, NO_POINT) ?: return
        val middle = nodes.get(nodes.size() / 2)
        val first = nodes.get(0)
        wayCandidates += WayCandidate(candidate, first, middle)
        coordinates.request(middle)
        // A street is located by its middle node; an area by the middle of the line between two of its corners.
        if (!candidate.isStreet) coordinates.request(first)
    }

    private fun collectNode(node: ReaderNode) {
        coordinates.put(node.id, node.lat, node.lon)
        bounds.include(node.lat, node.lon)
        if (!node.hasTags()) return
        Candidate.of("n${node.id}", node.stringTags(), GeoPoint(node.lat, node.lon))?.let(nodeCandidates::add)
    }

    /** A way that still needs its coordinates. */
    private class WayCandidate(val candidate: Candidate, val firstNode: Long, val middleNode: Long) {
        fun locate(coordinates: NodeCoordinates): Candidate? {
            val middle = coordinates[middleNode] ?: return null
            if (candidate.isStreet) return candidate.copy(point = middle)
            val first = coordinates[firstNode] ?: middle
            return candidate.copy(point = GeoPoint((first.latitude + middle.latitude) / 2, (first.longitude + middle.longitude) / 2))
        }
    }

    private companion object {
        /** Placeholder until a way is located. */
        val NO_POINT = GeoPoint(0.0, 0.0)
    }
}

/** An OSM element worth indexing, before its locality is known. */
internal data class Candidate(
    val osmId: String,
    val name: String?,
    val classification: Classification?,
    val address: AddressTags,
    val point: GeoPoint,
    val isStreet: Boolean,
    /** A city, town or village: its name can stand for "where" other things are. */
    val isLocalitySource: Boolean,
) {
    companion object {
        /** The candidate for an element with these [tags], or null if it is neither named, a street nor an address. */
        fun of(osmId: String, tags: Map<String, String>, point: GeoPoint): Candidate? {
            val name = tags["name"]?.trim()?.takeIf { it.isNotEmpty() }
            val address = AddressTags.from(tags)
            val settlement = TagClassifier.settlement(tags)
            val street = TagClassifier.street(tags)
            val classification = settlement ?: street ?: TagClassifier.pointOfInterest(tags)

            val named = name != null && classification != null
            if (!named && !address.isHouseAddress) return null
            return Candidate(
                osmId = osmId,
                name = name,
                classification = classification.takeIf { named },
                address = address,
                point = point,
                isStreet = named && street != null && settlement == null,
                isLocalitySource = named && settlement != null && settlement.rank >= TagClassifier.MIN_LOCALITY_RANK,
            )
        }
    }
}
