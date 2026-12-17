package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.GHRequest
import com.graphhopper.util.shapes.GHPoint
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Routes with GraphHopper on the routing graph of the installed region that covers the whole request.
 * Graphs are opened on first use, on [ioDispatcher], and the last few are kept (see [LoadedGraphs]);
 * searching runs on [computeDispatcher].
 *
 * `core:routing` wraps this as the app's `RoutingEngine`; it is a separate module because GraphHopper
 * is plain JVM code that tools/region-builder uses too.
 */
class GraphHopperRouter internal constructor(
    private val regions: Flow<List<InstalledRegion>>,
    private val ioDispatcher: CoroutineDispatcher,
    private val computeDispatcher: CoroutineDispatcher,
    private val graphs: LoadedGraphs,
) {
    constructor(
        regions: Flow<List<InstalledRegion>>,
        ioDispatcher: CoroutineDispatcher,
        computeDispatcher: CoroutineDispatcher,
    ) : this(regions, ioDispatcher, computeDispatcher, LoadedGraphs())

    // Queries are quick and a navigating user asks for one route at a time, so one lock also keeps
    // a graph from being evicted (and closed) while another request still uses it.
    private val lock = Mutex()

    /** Never throws for bad input or missing data: those are [RouteResult.Failure] values. */
    suspend fun route(request: RouteRequest): RouteResult {
        val candidates = candidateRegions(regions.first(), request)
        if (candidates.isEmpty()) return RouteResult.NoRoutingData
        return lock.withLock { routeThrough(candidates, request) }
    }

    private suspend fun routeThrough(candidates: List<InstalledRegion>, request: RouteRequest): RouteResult {
        var failure: RouteResult = RouteResult.NoRoutingData
        for (region in candidates) {
            val result = routeIn(region, request)
            if (result is RouteResult.Success) return result
            // "No data" says the least, so any other failure replaces it.
            if (result != RouteResult.NoRoutingData) failure = result
        }
        return failure
    }

    private suspend fun routeIn(region: InstalledRegion, request: RouteRequest): RouteResult {
        val graph = try {
            withContext(ioDispatcher) { graphs.get(region) }
        } catch (@Suppress("TooGenericExceptionCaught") error: RuntimeException) {
            // A graph from an incompatible builder version or a damaged file; routing elsewhere may still work.
            return RouteResult.Error("Cannot open routing data of ${region.name}: ${error.message}")
        } ?: return RouteResult.NoRoutingData

        return withContext(computeDispatcher) {
            graph.route(request.toGraphHopperRequest()).toRouteResult(request.mode)
        }
    }
}

private fun RouteRequest.toGraphHopperRequest(): GHRequest {
    val points = (listOf(from) + via + to).map { it.toGHPoint() }
    return GHRequest(points)
        .setProfile(RoutingProfiles.nameOf(mode))
        .setLocale(Locale.ENGLISH)
}

private fun GeoPoint.toGHPoint() = GHPoint(latitude, longitude)
