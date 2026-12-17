package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.GeoPoint
import java.util.Arrays

/**
 * Remembers the coordinates of a chosen set of OSM nodes, in 16 bytes per node, so that ways can be
 * located without keeping every node of the extract in memory.
 *
 * Usage: [request] ids while reading the ways, [freeze], then [put] coordinates while reading the nodes.
 */
internal class NodeCoordinates {
    private var requested = LongArray(INITIAL_CAPACITY)
    private var requestedCount = 0
    private var ids = LongArray(0)
    private var latitudes = IntArray(0)
    private var longitudes = IntArray(0)

    fun request(nodeId: Long) {
        if (requestedCount == requested.size) requested = requested.copyOf(requested.size * 2)
        requested[requestedCount++] = nodeId
    }

    /** Ends the request phase; ids are deduplicated and sorted for lookups. */
    fun freeze() {
        val sorted = requested.copyOf(requestedCount).also(Arrays::sort)
        ids = sorted.distinctSorted()
        latitudes = IntArray(ids.size) { MISSING }
        longitudes = IntArray(ids.size) { MISSING }
        requested = LongArray(0)
        requestedCount = 0
    }

    /** Stores the coordinates of node [nodeId] if it was requested. */
    fun put(nodeId: Long, latitude: Double, longitude: Double) {
        val index = Arrays.binarySearch(ids, nodeId)
        if (index < 0) return
        latitudes[index] = (latitude * SCALE).toInt()
        longitudes[index] = (longitude * SCALE).toInt()
    }

    /** The coordinates of [nodeId], or null if it was not requested or never seen (a way crossing the extract's edge). */
    operator fun get(nodeId: Long): GeoPoint? {
        val index = Arrays.binarySearch(ids, nodeId)
        if (index < 0 || latitudes[index] == MISSING) return null
        return GeoPoint(latitudes[index] / SCALE, longitudes[index] / SCALE)
    }

    private fun LongArray.distinctSorted(): LongArray {
        if (isEmpty()) return this
        var unique = 1
        for (index in 1 until size) {
            if (this[index] != this[unique - 1]) this[unique++] = this[index]
        }
        return copyOf(unique)
    }

    private companion object {
        const val INITIAL_CAPACITY = 1024

        /** 1e-7 degrees, about 1 cm: OSM's own precision. */
        const val SCALE = 1e7

        /** Outside the valid range of latitudes times [SCALE]. */
        const val MISSING = Int.MIN_VALUE
    }
}
