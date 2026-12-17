package dev.neoworks.pathways.core.routing

import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult

/**
 * The routing engine on iOS, where there is no routing library yet: every request is answered with
 * [RouteResult.NoRoutingData], which the route planner shows as "routing is not available".
 *
 * The graphs in the region packages are GraphHopper's, which needs a JVM. An iOS engine
 * (for example Valhalla, or GraphHopper behind a native bridge) would replace this object
 * in `iosMain`; nothing outside this module has to change.
 */
internal object UnsupportedRoutingEngine : RoutingEngine {
    override suspend fun route(request: RouteRequest): RouteResult = RouteResult.NoRoutingData
}
