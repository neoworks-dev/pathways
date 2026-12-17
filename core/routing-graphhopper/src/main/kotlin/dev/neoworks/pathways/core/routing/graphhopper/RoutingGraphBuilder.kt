package dev.neoworks.pathways.core.routing.graphhopper

import java.io.File

/**
 * Builds routing graphs for region packages. It lives next to the router so the builder and the app
 * share the GraphHopper version and profile setup, which a graph only works with if they match.
 */
object RoutingGraphBuilder {
    /**
     * Imports the OpenStreetMap extract [osmFile] (`.osm.pbf` or `.osm`) into a routing graph (profiles `car`,
     * `bike` and `foot`, with landmark data) in [graphDirectory], which must be empty or missing. Takes
     * minutes and about 1 GB of heap per 100 MB of extract. Throws on unreadable input.
     *
     * [minNetworkSize]: road networks cut off from the rest and smaller than this many nodes are dropped.
     */
    fun build(osmFile: File, graphDirectory: File, minNetworkSize: Int = PathwaysGraphHopper.DEFAULT_MIN_NETWORK_SIZE) {
        PathwaysGraphHopper.importOsm(osmFile, graphDirectory, minNetworkSize)
    }
}
