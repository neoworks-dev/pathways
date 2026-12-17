package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.GraphHopper
import com.graphhopper.GraphHopperConfig
import com.graphhopper.config.LMProfile
import com.graphhopper.routing.WeightingFactory
import java.io.File

/** GraphHopper with our [PathwaysWeightingFactory]; the only place where GraphHopper is configured. */
internal class PathwaysGraphHopper private constructor() : GraphHopper() {
    override fun createWeightingFactory(): WeightingFactory = PathwaysWeightingFactory(baseGraph, encodingManager)

    companion object {
        /** Road networks with fewer nodes than this that are cut off from the rest (islands) are dropped from the graph. */
        const val DEFAULT_MIN_NETWORK_SIZE = 200

        /**
         * Imports [osmFile] into a new graph in [graphDirectory], including the landmark data that makes
         * queries fast, and closes it. The directory must be empty or missing.
         */
        fun importOsm(osmFile: File, graphDirectory: File, minNetworkSize: Int = DEFAULT_MIN_NETWORK_SIZE) {
            val hopper = PathwaysGraphHopper()
            hopper.setOSMFile(osmFile.absolutePath)
            val config = config(graphDirectory, dataAccess = "RAM_STORE")
                .putObject("graph.sort", true)
                .putObject("prepare.min_network_size", minNetworkSize)
            hopper.init(config)
            hopper.importAndClose()
        }

        /**
         * Opens the graph in [graphDirectory] read-only, memory-mapped so that it needs no heap. Null if
         * there is no complete graph. Throws if the graph was built for another profile setup or GraphHopper version.
         */
        fun open(graphDirectory: File): PathwaysGraphHopper? {
            val hopper = PathwaysGraphHopper()
            hopper.setAllowWrites(false)
            hopper.init(config(graphDirectory, dataAccess = "MMAP"))
            return hopper.takeIf { it.load() }
        }

        private fun config(graphDirectory: File, dataAccess: String): GraphHopperConfig = GraphHopperConfig()
            .setProfiles(RoutingProfiles.all())
            .setLMProfiles(RoutingProfiles.all().map { LMProfile(it.name) })
            .putObject("graph.location", graphDirectory.absolutePath)
            .putObject("graph.dataaccess.default_type", dataAccess)
            .putObject("graph.encoded_values", RoutingProfiles.ENCODED_VALUES)
            // Several vehicles share the graph, so no road type may be dropped at import.
            .putObject("import.osm.ignored_highways", "")
    }
}
