package dev.neoworks.pathways.core.routing

import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult

/**
 * Computes routes offline from the routing data of installed regions.
 * Android uses GraphHopper; iOS returns [RouteResult.NoRoutingData] until an
 * engine is added there.
 */
interface RoutingEngine {
    suspend fun route(request: RouteRequest): RouteResult
}
