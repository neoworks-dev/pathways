package dev.neoworks.pathways.core.routing.graphhopper

import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import java.io.File

/**
 * A small least-recently-used cache of opened routing graphs. Opening maps the graph files and reads
 * the indexes (about a second for a country), so repeated routes in one area should not pay for it, but
 * a phone cannot keep every region open.
 *
 * Not thread-safe: the engine serializes access, which also guarantees that a graph is never closed while
 * a query runs on it.
 */
internal class LoadedGraphs(
    private val capacity: Int = DEFAULT_CAPACITY,
    private val open: (File) -> PathwaysGraphHopper? = { directory -> PathwaysGraphHopper.open(directory) },
) {
    private class Entry(val directory: File, val graph: PathwaysGraphHopper)

    private val entries = LinkedHashMap<RegionId, Entry>(capacity + 1, LOAD_FACTOR, true)

    /** The graph of [region], opened if needed; null if the region has no usable routing data. */
    fun get(region: InstalledRegion): PathwaysGraphHopper? {
        val directory = File(region.directory, PackageFileKind.Routing.installedName)
        val cached = entries[region.id]
        // A region that was updated lives in a new directory; the cached graph is stale then.
        if (cached != null && cached.directory == directory) return cached.graph
        cached?.let { remove(region.id) }

        val graph = open(directory) ?: return null
        entries[region.id] = Entry(directory, graph)
        evictOverflow()
        return graph
    }

    /** Closes every graph, e.g. when the app is trimming memory. */
    fun clear() {
        entries.keys.toList().forEach(::remove)
    }

    private fun evictOverflow() {
        while (entries.size > capacity) {
            remove(entries.keys.first())
        }
    }

    private fun remove(id: RegionId) {
        entries.remove(id)?.graph?.closeQuietly()
    }

    private companion object {
        const val DEFAULT_CAPACITY = 2
        const val LOAD_FACTOR = 0.75f
    }
}

/**
 * Closing unmaps the files through `sun.misc.Unsafe.invokeCleaner`, which some Android versions lack.
 * Then the mappings are released when the garbage collector finds the graph unreachable, which is
 * just as safe, only later.
 */
private fun PathwaysGraphHopper.closeQuietly() {
    try {
        close()
    } catch (_: RuntimeException) {
        // Intentionally ignored, see above.
    }
}
