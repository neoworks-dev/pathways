package dev.neoworks.pathways.core.routing

import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.routing.graphhopper.GraphHopperRouter

/**
 * The Android [RoutingEngine]: GraphHopper on the routing graphs of the installed regions.
 * The work is done by [GraphHopperRouter] (see `core:routing-graphhopper`).
 */
internal class GraphHopperRoutingEngine(regions: InstalledRegionRepository, dispatchers: AppDispatchers) : RoutingEngine {
    private val router = GraphHopperRouter(regions.installed, ioDispatcher = dispatchers.io, computeDispatcher = dispatchers.default)

    override suspend fun route(request: RouteRequest): RouteResult = router.route(request)
}
